package br.com.rotacerta.motorista.dominio;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import br.com.rotacerta.compartilhado.dominio.Periodo;
import br.com.rotacerta.compartilhado.dominio.RegraDeNegocioException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class AfastamentoTest {

    private static final Instant AGORA = Instant.parse("2026-12-04T15:00:00Z");
    private static final UUID MOTORISTA = UUID.randomUUID();

    private static Afastamento afastamento(TipoAfastamento tipo, String inicio, String fim, String observacao) {
        return Afastamento.registrar(MOTORISTA,
                new DadosAfastamento(tipo, LocalDate.parse(inicio), LocalDate.parse(fim), observacao), AGORA);
    }

    @Test
    void periodoVaiDaMeiaNoiteDoPrimeiroDiaAoFimDoUltimo() {
        Periodo periodo = afastamento(TipoAfastamento.FERIAS, "2026-12-20", "2026-12-30", null)
                .periodo(ZoneId.of("America/Sao_Paulo"));

        assertThat(periodo.inicio()).isEqualTo(Instant.parse("2026-12-20T03:00:00Z"));
        assertThat(periodo.fim()).isEqualTo(Instant.parse("2026-12-31T03:00:00Z"));
    }

    @Test
    void descreveOTipoEOsDias() {
        assertThat(afastamento(TipoAfastamento.FERIAS, "2026-12-20", "2026-12-30", null).descrever())
                .isEqualTo("férias de 20/12 a 30/12");
        assertThat(afastamento(TipoAfastamento.FOLGA, "2026-12-24", "2026-12-24", null).descrever())
                .isEqualTo("folga em 24/12");
    }

    @Test
    void cruzaQuandoTemAlgumDiaEmComum() {
        Afastamento ferias = afastamento(TipoAfastamento.FERIAS, "2026-12-20", "2026-12-30", null);

        assertThat(ferias.cruzaCom(LocalDate.parse("2026-12-30"), LocalDate.parse("2027-01-05"))).isTrue();
        assertThat(ferias.cruzaCom(LocalDate.parse("2026-12-31"), LocalDate.parse("2027-01-05"))).isFalse();
    }

    @Test
    void ultimoDiaNaoPodeSerAntesDoPrimeiro() {
        assertThatThrownBy(() -> afastamento(TipoAfastamento.ATESTADO, "2026-12-10", "2026-12-09", null))
                .isInstanceOf(RegraDeNegocioException.class);
    }

    @Test
    void outroMotivoPrecisaDeDescricao() {
        assertThatThrownBy(() -> afastamento(TipoAfastamento.OUTRO, "2026-12-10", "2026-12-10", " "))
                .isInstanceOf(RegraDeNegocioException.class)
                .hasMessageContaining("Descreva o motivo");
        assertThat(afastamento(TipoAfastamento.OUTRO, "2026-12-10", "2026-12-10", "Curso de direção defensiva")
                .observacao()).isEqualTo("Curso de direção defensiva");
    }

    @Test
    void temNoMaximoUmAno() {
        assertThatThrownBy(() -> afastamento(TipoAfastamento.LICENCA, "2026-01-01", "2027-01-02", null))
                .isInstanceOf(RegraDeNegocioException.class);
    }
}
