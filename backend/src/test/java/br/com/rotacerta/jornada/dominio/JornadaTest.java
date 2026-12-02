package br.com.rotacerta.jornada.dominio;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import br.com.rotacerta.compartilhado.dominio.RegraDeNegocioException;
import br.com.rotacerta.veiculo.dominio.TipoCombustivel;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class JornadaTest {

    private static final UUID ENTREGADOR = UUID.randomUUID();
    private static final Instant AGORA = Instant.parse("2026-12-02T15:00:00Z");
    private static final LocalDate HOJE = LocalDate.of(2026, 12, 2);

    @Test
    void abreJornadaComPrecoEmTresCasas() {
        Jornada jornada = Jornada.abrir(ENTREGADOR,
                new DadosJornada(HOJE, null, TipoCombustivel.GASOLINA, new BigDecimal("6.29"), "  chuva  "), AGORA);

        assertThat(jornada.precoLitro()).isEqualByComparingTo("6.290");
        assertThat(jornada.precoLitro().scale()).isEqualTo(3);
        assertThat(jornada.observacao()).isEqualTo("chuva");
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "-5", "50.001"})
    void rejeitaPrecoForaDoIntervalo(String preco) {
        DadosJornada dados = new DadosJornada(HOJE, null, TipoCombustivel.GASOLINA, new BigDecimal(preco), null);

        assertThatThrownBy(() -> Jornada.abrir(ENTREGADOR, dados, AGORA))
                .isInstanceOf(RegraDeNegocioException.class);
    }

    @Test
    void exigeDataECombustivel() {
        assertThatThrownBy(() -> Jornada.abrir(ENTREGADOR,
                new DadosJornada(null, null, TipoCombustivel.GASOLINA, BigDecimal.ONE, null), AGORA))
                .hasMessageContaining("data");
        assertThatThrownBy(() -> Jornada.abrir(ENTREGADOR,
                new DadosJornada(HOJE, null, null, BigDecimal.ONE, null), AGORA))
                .hasMessageContaining("combustível");
    }
}
