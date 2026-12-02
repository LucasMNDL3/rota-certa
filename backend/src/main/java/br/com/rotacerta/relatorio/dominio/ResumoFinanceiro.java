package br.com.rotacerta.relatorio.dominio;

import br.com.rotacerta.corrida.dominio.Corrida;
import br.com.rotacerta.despesa.dominio.CategoriaDespesa;
import br.com.rotacerta.despesa.dominio.Despesa;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Collection;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;

/**
 * Consolidação financeira de um conjunto de corridas e despesas (uma jornada ou um período).
 * Soma os valores gravados em cada corrida e nunca recalcula o combustível (RN08).
 *
 * @param custoDesgaste desgaste do veículo nas corridas (RN17)
 * @param custoTotal  combustível + desgaste + despesas
 * @param lucroLiquido ganhos − custo total (RN11)
 * @param custoPorKm  custo total ÷ km rodados; nulo quando não há km rodados (RN12)
 * @param ganhoPorKm  ganhos ÷ km rodados; nulo quando não há km rodados
 */
public record ResumoFinanceiro(
        int quantidadeCorridas,
        BigDecimal distanciaKm,
        int duracaoMinutos,
        BigDecimal litros,
        BigDecimal custoCombustivel,
        BigDecimal custoDesgaste,
        BigDecimal despesas,
        Map<CategoriaDespesa, BigDecimal> despesasPorCategoria,
        BigDecimal custoTotal,
        BigDecimal ganhos,
        BigDecimal lucroLiquido,
        BigDecimal custoPorKm,
        BigDecimal ganhoPorKm) {

    private static final int ESCALA_REAIS = 2;

    public ResumoFinanceiro {
        despesasPorCategoria = Collections.unmodifiableMap(new EnumMap<>(despesasPorCategoria.isEmpty()
                ? new EnumMap<>(CategoriaDespesa.class)
                : despesasPorCategoria));
    }

    public static ResumoFinanceiro consolidar(Collection<Corrida> corridas, Collection<Despesa> despesas) {
        Collection<Corrida> listaCorridas = corridas == null ? List.of() : corridas;
        Collection<Despesa> listaDespesas = despesas == null ? List.of() : despesas;

        BigDecimal distancia = somar(listaCorridas, corrida -> corrida.percurso().distanciaKm(), 2);
        BigDecimal litros = somar(listaCorridas, corrida -> corrida.custo().litros(), 3);
        BigDecimal custoCombustivel = somar(listaCorridas, corrida -> corrida.custo().valor(), ESCALA_REAIS);
        BigDecimal desgaste = somar(listaCorridas, Corrida::custoDesgaste, ESCALA_REAIS);
        BigDecimal ganhos = somar(listaCorridas, Corrida::ganho, ESCALA_REAIS);
        BigDecimal totalDespesas = somar(listaDespesas, Despesa::valor, ESCALA_REAIS);
        int duracao = listaCorridas.stream()
                .map(corrida -> corrida.percurso().duracaoMinutos())
                .filter(Objects::nonNull)
                .mapToInt(Integer::intValue)
                .sum();

        Map<CategoriaDespesa, BigDecimal> porCategoria = new EnumMap<>(CategoriaDespesa.class);
        listaDespesas.forEach(despesa -> porCategoria.merge(despesa.categoria(), despesa.valor(), BigDecimal::add));

        BigDecimal custoTotal = custoCombustivel.add(desgaste).add(totalDespesas);
        BigDecimal lucro = ganhos.subtract(custoTotal);

        return new ResumoFinanceiro(
                listaCorridas.size(),
                distancia,
                duracao,
                litros,
                custoCombustivel,
                desgaste,
                totalDespesas,
                porCategoria,
                custoTotal,
                ganhos,
                lucro,
                porKm(custoTotal, distancia),
                porKm(ganhos, distancia));
    }

    private static <T> BigDecimal somar(Collection<T> itens, Function<T, BigDecimal> valor, int escala) {
        return itens.stream()
                .map(valor)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(escala, RoundingMode.HALF_UP);
    }

    private static BigDecimal porKm(BigDecimal valor, BigDecimal distanciaKm) {
        return distanciaKm.signum() == 0 ? null : valor.divide(distanciaKm, ESCALA_REAIS, RoundingMode.HALF_UP);
    }
}
