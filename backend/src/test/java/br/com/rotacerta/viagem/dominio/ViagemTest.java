package br.com.rotacerta.viagem.dominio;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import br.com.rotacerta.compartilhado.dominio.Periodo;
import br.com.rotacerta.compartilhado.dominio.RegraDeNegocioException;
import br.com.rotacerta.veiculo.dominio.TipoCombustivel;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ViagemTest {

    static final Instant SAIDA = Instant.parse("2026-12-10T11:00:00Z");
    static final Instant RETORNO = Instant.parse("2026-12-10T21:00:00Z");
    static final UUID VEICULO = UUID.randomUUID();
    static final UUID MOTORISTA = UUID.randomUUID();

    static Viagem viagem(List<UUID> passageiros) {
        return Viagem.agendar(
                new DadosViagem(VEICULO, MOTORISTA, passageiros, SAIDA, RETORNO, null),
                Percurso.manual("Garagem, Goiânia", List.of("Anápolis, GO"), true, new BigDecimal("120")),
                new ParametrosDeCusto(TipoCombustivel.DIESEL, new BigDecimal("6.00"), new BigDecimal("10"),
                        new BigDecimal("0.55")),
                SAIDA.minusSeconds(86_400));
    }

    @Test
    void calculaCombustivelEDesgasteAoAgendar() {
        Viagem viagem = viagem(List.of());

        // 120 km ÷ 10 km/l = 12 L × R$ 6,00 = R$ 72,00; desgaste 120 × 0,55 = R$ 66,00
        assertThat(viagem.custoCombustivel().litros()).isEqualByComparingTo("12.000");
        assertThat(viagem.custoCombustivel().valor()).isEqualByComparingTo("72.00");
        assertThat(viagem.custoDesgaste()).isEqualByComparingTo("66.00");
        assertThat(viagem.custoDeRodagem()).isEqualByComparingTo("138.00");
    }

    @Test
    void ignoraPassageiroRepetido() {
        UUID maria = UUID.randomUUID();

        assertThat(viagem(List.of(maria, maria)).passageiroIds()).containsExactly(maria);
    }

    @Test
    void retornoPrecisaSerDepoisDaSaida() {
        assertThatThrownBy(() -> Viagem.periodoDe(SAIDA, SAIDA))
                .isInstanceOf(RegraDeNegocioException.class)
                .hasMessage("O retorno deve ser depois da saída.");
    }

    @Test
    void duraNoMaximoTrintaEUmDias() {
        assertThatThrownBy(() -> Viagem.periodoDe(SAIDA, SAIDA.plusSeconds(32L * 86_400)))
                .isInstanceOf(RegraDeNegocioException.class)
                .hasMessageContaining("31 dias");
    }

    @Test
    void situacaoDependeDoHorarioAtual() {
        Viagem viagem = viagem(List.of());

        assertThat(viagem.situacao(SAIDA.minusSeconds(1))).isEqualTo(SituacaoViagem.AGENDADA);
        assertThat(viagem.situacao(SAIDA)).isEqualTo(SituacaoViagem.EM_ANDAMENTO);
        assertThat(viagem.situacao(RETORNO)).isEqualTo(SituacaoViagem.CONCLUIDA);
    }

    @Test
    void canceladaLiberaAAgendaENaoPodeMaisSerAlterada() {
        Viagem viagem = viagem(List.of());
        Periodo mesmoHorario = new Periodo(SAIDA, RETORNO);
        assertThat(viagem.ocupa(mesmoHorario)).isTrue();

        viagem.cancelar("Evento adiado", SAIDA.minusSeconds(3600));

        assertThat(viagem.ocupa(mesmoHorario)).isFalse();
        assertThat(viagem.situacao(SAIDA)).isEqualTo(SituacaoViagem.CANCELADA);
        assertThat(viagem.motivoCancelamento()).isEqualTo("Evento adiado");
        assertThatThrownBy(() -> viagem.cancelar(null, SAIDA)).isInstanceOf(RegraDeNegocioException.class);
    }

    @Test
    void voltaNaHoraEmQueOutraSaiNaoOcupa() {
        assertThat(viagem(List.of()).ocupa(new Periodo(RETORNO, RETORNO.plusSeconds(3600)))).isFalse();
    }

    @Test
    void portariaFicaEmMaiusculasESemEspacos() {
        assertThat(Viagem.normalizarPortaria(" ot-75 ")).isEqualTo("OT-75");
        assertThat(Viagem.normalizarPortaria("75 / 2026")).isEqualTo("75/2026");
        assertThat(Viagem.normalizarPortaria("   ")).isNull();
        assertThatThrownBy(() -> Viagem.normalizarPortaria("#75"))
                .isInstanceOf(RegraDeNegocioException.class)
                .hasMessage("Portaria inválida. Use números e letras, como 75 ou 75/2026.");
    }

    @Test
    void retornoRegistradoNoMeioDaViagemLiberaOResto() {
        Viagem viagem = viagem(List.of());
        Instant voltou = SAIDA.plusSeconds(3 * 3600);

        viagem.registrarRetorno(voltou);

        assertThat(viagem.retorno()).isEqualTo(voltou);
        assertThat(viagem.ocupa(new Periodo(voltou, RETORNO))).isFalse();
        assertThat(viagem.situacao(voltou)).isEqualTo(SituacaoViagem.CONCLUIDA);
        assertThat(viagem.custoCombustivel().valor()).isEqualByComparingTo("72.00");
    }

    @Test
    void soRegistraRetornoDeViagemEmAndamento() {
        assertThatThrownBy(() -> viagem(List.of()).registrarRetorno(SAIDA.minusSeconds(60)))
                .isInstanceOf(RegraDeNegocioException.class)
                .hasMessage("A viagem ainda não saiu. Para desistir dela, cancele.");
        assertThatThrownBy(() -> viagem(List.of()).registrarRetorno(RETORNO))
                .isInstanceOf(RegraDeNegocioException.class)
                .hasMessage("A viagem já voltou.");
    }
}
