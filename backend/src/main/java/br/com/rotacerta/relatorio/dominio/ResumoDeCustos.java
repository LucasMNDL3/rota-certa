package br.com.rotacerta.relatorio.dominio;

import br.com.rotacerta.viagem.dominio.Despesa;
import br.com.rotacerta.viagem.dominio.Viagem;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Totais de um conjunto de viagens (RF16). Viagens canceladas ficam de fora; as despesas contam só se a
 * viagem dela estiver no conjunto.
 *
 * @param passageiros soma dos passageiros de cada viagem (a mesma pessoa em duas viagens conta duas vezes)
 * @param custoPorKm  total ÷ km, com 2 casas; zero quando não houve km
 */
public record ResumoDeCustos(int viagens, BigDecimal km, int passageiros, BigDecimal combustivel,
                             BigDecimal desgaste, BigDecimal despesas, BigDecimal total, BigDecimal custoPorKm) {

    public static ResumoDeCustos consolidar(List<Viagem> viagens, List<Despesa> despesas) {
        List<Viagem> validas = viagens.stream().filter(viagem -> !viagem.cancelada()).toList();
        Set<UUID> ids = validas.stream().map(Viagem::id).collect(Collectors.toSet());

        BigDecimal km = somar(validas.stream().map(viagem -> viagem.percurso().distanciaKm()).toList());
        BigDecimal combustivel = somar(validas.stream().map(viagem -> viagem.custoCombustivel().valor()).toList());
        BigDecimal desgaste = somar(validas.stream().map(Viagem::custoDesgaste).toList());
        BigDecimal somaDespesas = somar(despesas.stream()
                .filter(despesa -> ids.contains(despesa.viagemId()))
                .map(Despesa::valor)
                .toList());
        BigDecimal total = combustivel.add(desgaste).add(somaDespesas);
        BigDecimal porKm = km.signum() == 0
                ? BigDecimal.ZERO.setScale(2)
                : total.divide(km, 2, RoundingMode.HALF_UP);
        int passageiros = validas.stream().mapToInt(viagem -> viagem.passageiroIds().size()).sum();

        return new ResumoDeCustos(validas.size(), km, passageiros, combustivel, desgaste, somaDespesas, total, porKm);
    }

    private static BigDecimal somar(List<BigDecimal> valores) {
        return valores.stream().reduce(BigDecimal.ZERO, BigDecimal::add).setScale(2, RoundingMode.HALF_UP);
    }
}
