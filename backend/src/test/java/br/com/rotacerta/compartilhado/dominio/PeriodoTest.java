package br.com.rotacerta.compartilhado.dominio;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

@DisplayName("Período semiaberto [início, fim) (RN23)")
class PeriodoTest {

    private static final ZoneId BRASILIA = ZoneId.of("America/Sao_Paulo");

    private static Periodo de(String inicio, String fim) {
        return new Periodo(Instant.parse(inicio), Instant.parse(fim));
    }

    @ParameterizedTest(name = "[{0}, {1}) x [{2}, {3}) cruzam = {4}")
    @CsvSource({
        // Começa antes e termina no meio
        "2026-12-10T11:00:00Z, 2026-12-10T15:00:00Z, 2026-12-10T13:00:00Z, 2026-12-10T18:00:00Z, true",
        // Um dentro do outro
        "2026-12-10T11:00:00Z, 2026-12-10T21:00:00Z, 2026-12-10T13:00:00Z, 2026-12-10T14:00:00Z, true",
        // Volta exatamente quando o outro sai: não cruza
        "2026-12-10T11:00:00Z, 2026-12-10T15:00:00Z, 2026-12-10T15:00:00Z, 2026-12-10T18:00:00Z, false",
        // Totalmente depois
        "2026-12-10T11:00:00Z, 2026-12-10T15:00:00Z, 2026-12-11T11:00:00Z, 2026-12-11T15:00:00Z, false",
    })
    void cruzaComNosDoisSentidos(String inicioA, String fimA, String inicioB, String fimB, boolean esperado) {
        Periodo a = de(inicioA, fimA);
        Periodo b = de(inicioB, fimB);

        assertThat(a.cruzaCom(b)).isEqualTo(esperado);
        assertThat(b.cruzaCom(a)).isEqualTo(esperado);
    }

    @Test
    void fimPrecisaSerDepoisDoInicio() {
        assertThatThrownBy(() -> de("2026-12-10T11:00:00Z", "2026-12-10T11:00:00Z"))
                .isInstanceOf(RegraDeNegocioException.class);
    }

    @Test
    void diasInteirosNoFusoDeBrasilia() {
        Periodo dias = Periodo.dosDias(LocalDate.of(2026, 12, 10), LocalDate.of(2026, 12, 12), BRASILIA);

        assertThat(dias.inicio()).isEqualTo(Instant.parse("2026-12-10T03:00:00Z"));
        assertThat(dias.fim()).isEqualTo(Instant.parse("2026-12-13T03:00:00Z"));
        assertThat(dias.ultimoDia(BRASILIA)).isEqualTo(LocalDate.of(2026, 12, 12));
    }

    @Test
    void descreveNoMesmoDiaOuEntreDias() {
        assertThat(de("2026-12-10T11:00:00Z", "2026-12-10T21:00:00Z").descrever(BRASILIA))
                .isEqualTo("10/12 das 08:00 às 18:00");
        assertThat(de("2026-12-10T11:00:00Z", "2026-12-12T21:30:00Z").descrever(BRASILIA))
                .isEqualTo("de 10/12 08:00 a 12/12 18:30");
    }
}
