package br.com.rotacerta.veiculo.dominio;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import br.com.rotacerta.compartilhado.dominio.RegraDeNegocioException;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class VeiculoTest {

    private static final UUID ENTREGADOR = UUID.randomUUID();
    private static final Instant AGORA = Instant.parse("2026-12-02T15:00:00Z");

    private static DadosVeiculo flex() {
        return new DadosVeiculo("Gol", TipoVeiculo.CARRO, "VW", "Gol 1.0", 2018, "abc-1d23",
                Map.of(TipoCombustivel.GASOLINA, new BigDecimal("12.5"), TipoCombustivel.ETANOL, new BigDecimal("8.7")));
    }

    @Test
    void cadastraAtivoComConsumoPorCombustivel() {
        Veiculo veiculo = Veiculo.cadastrar(ENTREGADOR, flex(), AGORA);

        assertThat(veiculo.ativo()).isTrue();
        assertThat(veiculo.consumoPara(TipoCombustivel.GASOLINA)).isEqualByComparingTo("12.50");
        assertThat(veiculo.consumoPara(TipoCombustivel.ETANOL)).isEqualByComparingTo("8.70");
    }

    @Test
    void falhaAoPedirConsumoDeCombustivelQueNaoAceita() {
        Veiculo veiculo = Veiculo.cadastrar(ENTREGADOR, flex(), AGORA);

        assertThatThrownBy(() -> veiculo.consumoPara(TipoCombustivel.DIESEL))
                .isInstanceOf(RegraDeNegocioException.class)
                .hasMessageContaining("diesel");
    }

    @Test
    void exigeAoMenosUmConsumo() {
        DadosVeiculo semConsumo = new DadosVeiculo("Moto", TipoVeiculo.MOTO, null, null, null, null, Map.of());

        assertThatThrownBy(() -> Veiculo.cadastrar(ENTREGADOR, semConsumo, AGORA))
                .isInstanceOf(RegraDeNegocioException.class)
                .hasMessageContaining("pelo menos um combustível");
    }

    @ParameterizedTest
    @ValueSource(strings = {"0.99", "100.01", "0"})
    void rejeitaConsumoForaDoIntervalo(String consumo) {
        DadosVeiculo dados = new DadosVeiculo("Moto", TipoVeiculo.MOTO, null, null, null, null,
                Map.of(TipoCombustivel.GASOLINA, new BigDecimal(consumo)));

        assertThatThrownBy(() -> Veiculo.cadastrar(ENTREGADOR, dados, AGORA))
                .isInstanceOf(RegraDeNegocioException.class)
                .hasMessageContaining("entre 1 e 100");
    }

    @ParameterizedTest
    @CsvSource({"abc-1d23, ABC1D23", "ABC 1234, ABC1234", "'', ''"})
    void normalizaPlacasAntigasEMercosul(String entrada, String esperada) {
        assertThat(Veiculo.normalizarPlaca(entrada)).isEqualTo(esperada.isEmpty() ? null : esperada);
    }

    @ParameterizedTest
    @ValueSource(strings = {"AB12345", "ABCD123", "1234ABC"})
    void rejeitaPlacaInvalida(String placa) {
        assertThatThrownBy(() -> Veiculo.normalizarPlaca(placa))
                .isInstanceOf(RegraDeNegocioException.class)
                .hasMessageContaining("Placa inválida");
    }

    @Test
    void veiculoDesativadoNaoPodeSerUsado() {
        Veiculo veiculo = Veiculo.cadastrar(ENTREGADOR, flex(), AGORA);
        veiculo.desativar();

        assertThatThrownBy(veiculo::garantirAtivo)
                .isInstanceOf(RegraDeNegocioException.class)
                .hasMessageContaining("desativado");

        veiculo.reativar();
        veiculo.garantirAtivo();
    }

    @Test
    void consumosExpostosSaoSomenteLeitura() {
        Veiculo veiculo = Veiculo.cadastrar(ENTREGADOR, flex(), AGORA);

        assertThatThrownBy(() -> veiculo.consumos().put(TipoCombustivel.GNV, BigDecimal.TEN))
                .isInstanceOf(UnsupportedOperationException.class);
    }
}
