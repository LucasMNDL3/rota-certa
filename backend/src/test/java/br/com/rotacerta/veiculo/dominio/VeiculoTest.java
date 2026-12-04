package br.com.rotacerta.veiculo.dominio;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import br.com.rotacerta.compartilhado.dominio.Periodo;
import br.com.rotacerta.compartilhado.dominio.RegraDeNegocioException;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class VeiculoTest {

    private static final Instant AGORA = Instant.parse("2026-12-04T15:00:00Z");
    private static final Map<TipoCombustivel, BigDecimal> FLEX =
            Map.of(TipoCombustivel.GASOLINA, new BigDecimal("12.5"), TipoCombustivel.ETANOL, new BigDecimal("8.7"));

    private static DadosVeiculo dados(String prefixo, TipoVeiculo tipo, int lugares, CategoriaCnh cnh) {
        return new DadosVeiculo(prefixo, tipo, "Fiat", "Strada", 2022, "abc-1d23", lugares, cnh, FLEX);
    }

    private static Veiculo carro() {
        return Veiculo.cadastrar(dados(" v-01 ", TipoVeiculo.CARRO, 4, CategoriaCnh.B), AGORA);
    }

    @Test
    void cadastraAtivoComPrefixoEmMaiusculasEPlacaNormalizada() {
        Veiculo veiculo = carro();

        assertThat(veiculo.ativo()).isTrue();
        assertThat(veiculo.prefixo()).isEqualTo("V-01");
        assertThat(veiculo.placa()).isEqualTo("ABC1D23");
        assertThat(veiculo.consumoPara(TipoCombustivel.ETANOL)).isEqualByComparingTo("8.70");
    }

    @Test
    void juntaEspacosRepetidosDoPrefixo() {
        assertThat(Veiculo.normalizarPrefixo("amb   03")).isEqualTo("AMB 03");
    }

    @ParameterizedTest
    @ValueSource(strings = {"-V01", "V_01", "V.01", "PREFIXO-COM-MAIS-DE-20"})
    void rejeitaPrefixoInvalido(String prefixo) {
        assertThatThrownBy(() -> Veiculo.cadastrar(dados(prefixo, TipoVeiculo.CARRO, 4, CategoriaCnh.B), AGORA))
                .isInstanceOf(RegraDeNegocioException.class)
                .hasMessageContaining("refixo");
    }

    @Test
    void falhaAoPedirConsumoDeCombustivelQueNaoAceita() {
        assertThatThrownBy(() -> carro().consumoPara(TipoCombustivel.DIESEL))
                .isInstanceOf(RegraDeNegocioException.class)
                .hasMessage("O veículo V-01 não tem consumo cadastrado para diesel.");
    }

    @Test
    void naoLevaMaisPassageirosQueOsLugares() {
        Veiculo guincho = Veiculo.cadastrar(dados("G-01", TipoVeiculo.GUINCHO, 1, CategoriaCnh.C), AGORA);

        guincho.garantirLugaresPara(1);
        assertThatThrownBy(() -> guincho.garantirLugaresPara(2))
                .isInstanceOf(RegraDeNegocioException.class)
                .hasMessage("O veículo G-01 tem 1 lugar para passageiros e a viagem tem 2.");
    }

    @Test
    void caminhaoSemLugaresNaoLevaPassageiro() {
        Veiculo caminhao = Veiculo.cadastrar(dados("CM-01", TipoVeiculo.CAMINHAO, 0, CategoriaCnh.C), AGORA);

        assertThatThrownBy(() -> caminhao.garantirLugaresPara(1)).isInstanceOf(RegraDeNegocioException.class);
    }

    @Test
    void vanComMaisDe8LugaresExigeCnhD() {
        assertThatThrownBy(() -> Veiculo.cadastrar(dados("VAN-01", TipoVeiculo.VAN, 15, CategoriaCnh.B), AGORA))
                .isInstanceOf(RegraDeNegocioException.class)
                .hasMessageContaining("exige CNH D ou E");

        Veiculo van = Veiculo.cadastrar(dados("VAN-01", TipoVeiculo.VAN, 15, CategoriaCnh.D), AGORA);
        assertThat(van.categoriaCnh()).isEqualTo(CategoriaCnh.D);
    }

    @Test
    void veiculoNaoExigeCategoriaDeMoto() {
        assertThatThrownBy(() -> Veiculo.cadastrar(dados("V-02", TipoVeiculo.CARRO, 4, CategoriaCnh.A), AGORA))
                .isInstanceOf(RegraDeNegocioException.class)
                .hasMessage("A CNH exigida pelo veículo deve ser B, C, D ou E.");
    }

    @Test
    void lugaresEntreZeroESessenta() {
        assertThatThrownBy(() -> Veiculo.cadastrar(dados("V-03", TipoVeiculo.CARRO, 61, CategoriaCnh.D), AGORA))
                .isInstanceOf(RegraDeNegocioException.class);
        assertThatThrownBy(() -> Veiculo.cadastrar(dados("V-03", TipoVeiculo.CARRO, -1, CategoriaCnh.B), AGORA))
                .isInstanceOf(RegraDeNegocioException.class);
    }

    @Test
    void exigeAoMenosUmCombustivelComConsumoValido() {
        assertThatThrownBy(() -> Veiculo.cadastrar(new DadosVeiculo("V-04", TipoVeiculo.CARRO, null, null, null, null,
                4, CategoriaCnh.B, Map.of()), AGORA))
                .isInstanceOf(RegraDeNegocioException.class);
        assertThatThrownBy(() -> Veiculo.cadastrar(new DadosVeiculo("V-04", TipoVeiculo.CARRO, null, null, null, null,
                4, CategoriaCnh.B, Map.of(TipoCombustivel.DIESEL, new BigDecimal("0.5"))), AGORA))
                .isInstanceOf(RegraDeNegocioException.class);
    }

    @Test
    void desativadoNaoEntraEmViagem() {
        Veiculo veiculo = carro();
        veiculo.desativar();

        assertThatThrownBy(veiculo::garantirAtivo)
                .isInstanceOf(RegraDeNegocioException.class)
                .hasMessage("O veículo V-01 está desativado.");
    }

    @Test
    void manutencaoComPrevisaoTiraDaEscalaSoAteAPrevisao() {
        Veiculo veiculo = carro();
        Instant previsao = AGORA.plus(Duration.ofDays(2));

        veiculo.marcarIndisponivel(MotivoIndisponibilidade.MANUTENCAO, AGORA, previsao);

        assertThat(veiculo.indisponivelDurante(new Periodo(AGORA.plusSeconds(3600), AGORA.plusSeconds(7200))))
                .isPresent();
        assertThat(veiculo.indisponivelDurante(new Periodo(previsao, previsao.plusSeconds(3600)))).isEmpty();
        assertThat(veiculo.indisponibilidade().orElseThrow().descrever(ZoneId.of("America/Sao_Paulo")))
                .isEqualTo("em manutenção desde 04/12 às 12:00, com previsão até 06/12 às 12:00");
    }

    @Test
    void emUsoSemPrevisaoBloqueiaAteSerLiberado() {
        Veiculo veiculo = carro();
        veiculo.marcarIndisponivel(MotivoIndisponibilidade.EM_USO, AGORA, null);
        Periodo semanaQueVem = new Periodo(AGORA.plus(Duration.ofDays(7)), AGORA.plus(Duration.ofDays(8)));

        assertThat(veiculo.indisponivelDurante(semanaQueVem)).isPresent();

        veiculo.liberar();

        assertThat(veiculo.indisponibilidade()).isEmpty();
        assertThat(veiculo.indisponivelDurante(semanaQueVem)).isEmpty();
    }

    @Test
    void viagemQueVoltouAntesDeMarcarNaoChoca() {
        Veiculo veiculo = carro();
        veiculo.marcarIndisponivel(MotivoIndisponibilidade.MANUTENCAO, AGORA, null);

        assertThat(veiculo.indisponivelDurante(new Periodo(AGORA.minusSeconds(7200), AGORA))).isEmpty();
    }

    @Test
    void trocarSoAPrevisaoMantemOInicioETrocarOMotivoRecomeca() {
        Veiculo veiculo = carro();
        veiculo.marcarIndisponivel(MotivoIndisponibilidade.MANUTENCAO, AGORA, null);
        Instant depois = AGORA.plusSeconds(3600);

        veiculo.marcarIndisponivel(MotivoIndisponibilidade.MANUTENCAO, depois, depois.plus(Duration.ofDays(1)));
        assertThat(veiculo.indisponibilidade().orElseThrow().desde()).isEqualTo(AGORA);

        veiculo.marcarIndisponivel(MotivoIndisponibilidade.EM_USO, depois, null);
        assertThat(veiculo.indisponibilidade().orElseThrow().desde()).isEqualTo(depois);
    }

    @Test
    void previsaoDeLiberacaoPrecisaSerNoFuturo() {
        assertThatThrownBy(() -> carro().marcarIndisponivel(MotivoIndisponibilidade.MANUTENCAO, AGORA, AGORA))
                .isInstanceOf(RegraDeNegocioException.class)
                .hasMessage("A previsão de liberação deve ser depois de agora.");
    }

    @Test
    void depoisDaPrevisaoOVeiculoVoltaSozinhoParaAEscala() {
        Indisponibilidade manutencao = new Indisponibilidade(MotivoIndisponibilidade.MANUTENCAO, AGORA,
                AGORA.plusSeconds(3600));

        assertThat(manutencao.vigenteEm(AGORA.plusSeconds(1800))).isTrue();
        assertThat(manutencao.vigenteEm(AGORA.plusSeconds(3600))).isFalse();
    }

    @Test
    void veiculoDesativadoNaoPodeSerMarcado() {
        Veiculo veiculo = carro();
        veiculo.desativar();

        assertThatThrownBy(() -> veiculo.marcarIndisponivel(MotivoIndisponibilidade.EM_USO, AGORA, null))
                .isInstanceOf(RegraDeNegocioException.class)
                .hasMessage("O veículo V-01 está desativado.");
    }
}
