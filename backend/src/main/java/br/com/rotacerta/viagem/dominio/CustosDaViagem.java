package br.com.rotacerta.viagem.dominio;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/**
 * Custo completo de uma viagem (RN26): combustível + desgaste + despesas.
 *
 * @param custoPorKm         total ÷ distância, com 2 casas
 * @param custoPorPassageiro total ÷ passageiros, com 2 casas; nulo quando a viagem não leva passageiros
 */
public record CustosDaViagem(BigDecimal combustivel, BigDecimal desgaste, BigDecimal despesas, BigDecimal total,
                             BigDecimal custoPorKm, BigDecimal custoPorPassageiro) {

    public static CustosDaViagem de(Viagem viagem, List<Despesa> despesas) {
        BigDecimal somaDespesas = despesas.stream()
                .map(Despesa::valor)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
        BigDecimal total = viagem.custoDeRodagem().add(somaDespesas);
        BigDecimal porKm = total.divide(viagem.percurso().distanciaKm(), 2, RoundingMode.HALF_UP);
        int passageiros = viagem.passageiroIds().size();
        BigDecimal porPassageiro = passageiros == 0
                ? null
                : total.divide(BigDecimal.valueOf(passageiros), 2, RoundingMode.HALF_UP);
        return new CustosDaViagem(viagem.custoCombustivel().valor(), viagem.custoDesgaste(), somaDespesas, total,
                porKm, porPassageiro);
    }
}
