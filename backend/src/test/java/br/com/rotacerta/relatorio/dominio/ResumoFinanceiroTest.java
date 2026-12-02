package br.com.rotacerta.relatorio.dominio;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.rotacerta.corrida.dominio.Corrida;
import br.com.rotacerta.corrida.dominio.DetalhesCorrida;
import br.com.rotacerta.corrida.dominio.ParametrosDeCusto;
import br.com.rotacerta.corrida.dominio.Percurso;
import br.com.rotacerta.despesa.dominio.CategoriaDespesa;
import br.com.rotacerta.despesa.dominio.DadosDespesa;
import br.com.rotacerta.despesa.dominio.Despesa;
import br.com.rotacerta.veiculo.dominio.TipoCombustivel;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ResumoFinanceiroTest {

    private static final UUID ENTREGADOR = UUID.randomUUID();
    private static final UUID JORNADA = UUID.randomUUID();
    private static final Instant AGORA = Instant.parse("2026-12-02T15:00:00Z");
    private static final ParametrosDeCusto MOTO =
            new ParametrosDeCusto(TipoCombustivel.GASOLINA, new BigDecimal("6.29"), new BigDecimal("38"));

    private static Corrida corrida(String km, String recebido) {
        return Corrida.registrar(ENTREGADOR, JORNADA, UUID.randomUUID(),
                Percurso.manual(null, null, new BigDecimal(km)), MOTO,
                new DetalhesCorrida(recebido == null ? null : new BigDecimal(recebido), null, null), AGORA);
    }

    private static Despesa despesa(CategoriaDespesa categoria, String valor) {
        return Despesa.registrar(ENTREGADOR, JORNADA, new DadosDespesa(categoria, "x", new BigDecimal(valor)), AGORA);
    }

    @Test
    void consolidaCorridasEDespesas() {
        // custo: 7,4 km → R$ 1,22   |   12,6 km → 12,6 × 6,29 ÷ 38 = 2,0856 → R$ 2,09
        List<Corrida> corridas = List.of(corrida("7.4", "12.00"), corrida("12.6", "18.50"), corrida("3", null));
        List<Despesa> despesas = List.of(
                despesa(CategoriaDespesa.ALIMENTACAO, "25.00"),
                despesa(CategoriaDespesa.ALIMENTACAO, "5.50"),
                despesa(CategoriaDespesa.ESTACIONAMENTO, "4.00"));

        ResumoFinanceiro resumo = ResumoFinanceiro.consolidar(corridas, despesas);

        // 3 km → 3 × 6,29 ÷ 38 = 0,4965 → R$ 0,50
        assertThat(resumo.quantidadeCorridas()).isEqualTo(3);
        assertThat(resumo.distanciaKm()).isEqualByComparingTo("23.00");
        assertThat(resumo.custoCombustivel()).isEqualByComparingTo("3.81");
        assertThat(resumo.despesas()).isEqualByComparingTo("34.50");
        assertThat(resumo.despesasPorCategoria())
                .containsEntry(CategoriaDespesa.ALIMENTACAO, new BigDecimal("30.50"))
                .containsEntry(CategoriaDespesa.ESTACIONAMENTO, new BigDecimal("4.00"))
                .doesNotContainKey(CategoriaDespesa.PEDAGIO);
        assertThat(resumo.custoTotal()).isEqualByComparingTo("38.31");
        assertThat(resumo.ganhos()).isEqualByComparingTo("30.50");
        assertThat(resumo.lucroLiquido()).isEqualByComparingTo("-7.81");
        // 38,31 ÷ 23 = 1,6656 → 1,67   |   30,50 ÷ 23 = 1,3260 → 1,33
        assertThat(resumo.custoPorKm()).isEqualByComparingTo("1.67");
        assertThat(resumo.ganhoPorKm()).isEqualByComparingTo("1.33");
    }

    @Test
    void desgasteDoVeiculoEntraNoCustoTotalENoLucro() {
        ParametrosDeCusto comDesgaste = new ParametrosDeCusto(TipoCombustivel.GASOLINA, new BigDecimal("6.29"),
                new BigDecimal("38"), new BigDecimal("0.1875"));
        Corrida corrida = Corrida.registrar(ENTREGADOR, JORNADA, UUID.randomUUID(),
                Percurso.manual(null, null, new BigDecimal("7.4")), comDesgaste,
                new DetalhesCorrida(new BigDecimal("12.00"), null, null), AGORA);

        ResumoFinanceiro resumo = ResumoFinanceiro.consolidar(List.of(corrida),
                List.of(despesa(CategoriaDespesa.ALIMENTACAO, "5.00")));

        // combustível 1,22 + desgaste 1,39 + despesas 5,00 = 7,61
        assertThat(resumo.custoDesgaste()).isEqualByComparingTo("1.39");
        assertThat(resumo.custoTotal()).isEqualByComparingTo("7.61");
        assertThat(resumo.lucroLiquido()).isEqualByComparingTo("4.39");
        // 7,61 ÷ 7,4 = 1,0284 → 1,03
        assertThat(resumo.custoPorKm()).isEqualByComparingTo("1.03");
    }

    @Test
    void semCorridasNaoCalculaIndicadoresPorKm() {
        ResumoFinanceiro resumo = ResumoFinanceiro.consolidar(List.of(), List.of(despesa(CategoriaDespesa.LAVAGEM, "20")));

        assertThat(resumo.quantidadeCorridas()).isZero();
        assertThat(resumo.distanciaKm()).isEqualByComparingTo("0");
        assertThat(resumo.lucroLiquido()).isEqualByComparingTo("-20.00");
        assertThat(resumo.custoPorKm()).isNull();
        assertThat(resumo.ganhoPorKm()).isNull();
    }

    @Test
    void conjuntoVazioResultaEmZeros() {
        ResumoFinanceiro resumo = ResumoFinanceiro.consolidar(List.of(), List.of());

        assertThat(resumo.custoTotal()).isEqualByComparingTo("0");
        assertThat(resumo.despesasPorCategoria()).isEmpty();
    }
}
