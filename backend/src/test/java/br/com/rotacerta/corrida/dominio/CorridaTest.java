package br.com.rotacerta.corrida.dominio;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import br.com.rotacerta.compartilhado.dominio.RegraDeNegocioException;
import br.com.rotacerta.veiculo.dominio.TipoCombustivel;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class CorridaTest {

    private static final UUID ENTREGADOR = UUID.randomUUID();
    private static final UUID JORNADA = UUID.randomUUID();
    private static final UUID VEICULO = UUID.randomUUID();
    private static final Instant AGORA = Instant.parse("2026-12-02T15:00:00Z");

    private static final ParametrosDeCusto GASOLINA_MOTO =
            new ParametrosDeCusto(TipoCombustivel.GASOLINA, new BigDecimal("6.29"), new BigDecimal("38"));

    @Test
    void registrarCalculaOCustoEGuardaOsParametros() {
        Corrida corrida = Corrida.registrar(ENTREGADOR, JORNADA, VEICULO,
                Percurso.manual("Restaurante", "Cliente", new BigDecimal("7.4")), GASOLINA_MOTO,
                new DetalhesCorrida(new BigDecimal("12.00"), "iFood", null), AGORA);

        assertThat(corrida.id()).isNotNull();
        assertThat(corrida.custo().litros()).isEqualByComparingTo("0.195");
        assertThat(corrida.custo().valor()).isEqualByComparingTo("1.22");
        assertThat(corrida.parametros()).isEqualTo(GASOLINA_MOTO);
        assertThat(corrida.ganho()).isEqualByComparingTo("12.00");
        assertThat(corrida.saldo()).isEqualByComparingTo("10.78");
    }

    @Test
    void corridaSemValorRecebidoTemGanhoZero() {
        Corrida corrida = Corrida.registrar(ENTREGADOR, JORNADA, VEICULO,
                Percurso.manual(null, null, new BigDecimal("5")), GASOLINA_MOTO, null, AGORA);

        assertThat(corrida.ganho()).isEqualByComparingTo("0");
        assertThat(corrida.saldo()).isEqualByComparingTo(corrida.custo().valor().negate());
    }

    @Test
    void reconstituirNaoRecalculaOCusto() {
        // Snapshot (RN08): mesmo que a conta dê outro valor hoje, vale o que foi gravado.
        CustoCombustivel gravado = new CustoCombustivel(new BigDecimal("0.200"), new BigDecimal("1.30"));

        Corrida corrida = Corrida.reconstituir(UUID.randomUUID(), ENTREGADOR, JORNADA, VEICULO,
                Percurso.manual(null, null, new BigDecimal("7.4")), GASOLINA_MOTO, gravado,
                new BigDecimal("0.50"), DetalhesCorrida.VAZIO, AGORA);

        assertThat(corrida.custo()).isEqualTo(gravado);
        assertThat(corrida.custoDesgaste()).isEqualByComparingTo("0.50");
    }

    @Test
    void atualizarDetalhesNaoMexeNoCusto() {
        Corrida corrida = Corrida.registrar(ENTREGADOR, JORNADA, VEICULO,
                Percurso.manual(null, null, new BigDecimal("7.4")), GASOLINA_MOTO, null, AGORA);
        CustoCombustivel antes = corrida.custo();

        corrida.atualizarDetalhes(new DetalhesCorrida(new BigDecimal("15.5"), "99Food", "gorjeta"));

        assertThat(corrida.custo()).isEqualTo(antes);
        assertThat(corrida.detalhes().valorRecebido()).isEqualByComparingTo("15.50");
        assertThat(corrida.detalhes().plataforma()).isEqualTo("99Food");
    }

    @Test
    void desgasteDoVeiculoEntraNoCustoTotalENoSaldo() {
        // Pneus 450/12.000 + óleo 50/1.000 + desvalorização 3.000/30.000 = R$ 0,1875 por km
        ParametrosDeCusto comDesgaste = new ParametrosDeCusto(TipoCombustivel.GASOLINA, new BigDecimal("6.29"),
                new BigDecimal("38"), new BigDecimal("0.1875"));

        Corrida corrida = Corrida.registrar(ENTREGADOR, JORNADA, VEICULO,
                Percurso.manual(null, null, new BigDecimal("7.4")), comDesgaste,
                new DetalhesCorrida(new BigDecimal("12.00"), null, null), AGORA);

        // 7,4 × 0,1875 = 1,3875 → R$ 1,39
        assertThat(corrida.custo().valor()).isEqualByComparingTo("1.22");
        assertThat(corrida.custoDesgaste()).isEqualByComparingTo("1.39");
        assertThat(corrida.custoTotal()).isEqualByComparingTo("2.61");
        assertThat(corrida.saldo()).isEqualByComparingTo("9.39");
    }

    @Test
    void semDesgasteCadastradoOCustoTotalEhSoOCombustivel() {
        Corrida corrida = Corrida.registrar(ENTREGADOR, JORNADA, VEICULO,
                Percurso.manual(null, null, new BigDecimal("7.4")), GASOLINA_MOTO, null, AGORA);

        assertThat(corrida.custoDesgaste()).isEqualByComparingTo("0");
        assertThat(corrida.custoTotal()).isEqualByComparingTo(corrida.custo().valor());
    }

    @Test
    void parametrosRejeitamDesgasteNegativo() {
        assertThatThrownBy(() -> new ParametrosDeCusto(TipoCombustivel.GASOLINA, BigDecimal.ONE, BigDecimal.TEN,
                new BigDecimal("-0.01")))
                .isInstanceOf(RegraDeNegocioException.class);
    }

    @Nested
    class PercursoTest {

        @Test
        void distanciaManualEhArredondadaParaDuasCasas() {
            Percurso percurso = Percurso.manual("A", "B", new BigDecimal("7.456"));

            assertThat(percurso.distanciaKm()).isEqualByComparingTo("7.46");
            assertThat(percurso.modo()).isEqualTo(ModoDistancia.MANUAL);
        }

        @Test
        void origemEDestinoEmBrancoViramNulos() {
            Percurso percurso = Percurso.manual("  ", "", BigDecimal.TEN);

            assertThat(percurso.origem()).isNull();
            assertThat(percurso.destino()).isNull();
        }

        @Test
        void rejeitaDistanciaAcimaDoLimite() {
            assertThatThrownBy(() -> Percurso.manual(null, null, new BigDecimal("2000.01")))
                    .isInstanceOf(RegraDeNegocioException.class)
                    .hasMessageContaining("no máximo");
        }

        @Test
        void rotaCalculadaExigeCoordenadas() {
            Ponto semCoordenadas = Ponto.somenteEndereco("Rua 1");

            assertThatThrownBy(() -> new Percurso(semCoordenadas, semCoordenadas, BigDecimal.ONE, 3,
                    ModoDistancia.ROTA_CALCULADA))
                    .isInstanceOf(RegraDeNegocioException.class)
                    .hasMessageContaining("coordenadas");
        }

        @Test
        void pontoExigeLatitudeELongitudeJuntas() {
            assertThatThrownBy(() -> new Ponto("Rua 1", -16.6, null))
                    .isInstanceOf(RegraDeNegocioException.class);
        }
    }

    @Nested
    class DetalhesTest {

        @Test
        void rejeitaValorRecebidoNegativo() {
            assertThatThrownBy(() -> new DetalhesCorrida(new BigDecimal("-1"), null, null))
                    .isInstanceOf(RegraDeNegocioException.class)
                    .hasMessageContaining("negativo");
        }

        @Test
        void aceitaValorRecebidoZero() {
            assertThat(new DetalhesCorrida(BigDecimal.ZERO, null, null).valorRecebido()).isEqualByComparingTo("0");
        }

        @Test
        void rejeitaPlataformaLonga() {
            assertThatThrownBy(() -> new DetalhesCorrida(null, "x".repeat(41), null))
                    .isInstanceOf(RegraDeNegocioException.class);
        }
    }
}
