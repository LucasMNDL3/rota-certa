package br.com.rotacerta.viagem.dominio;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import br.com.rotacerta.compartilhado.dominio.RegraDeNegocioException;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class DespesaTest {

    private static final UUID VIAGEM = UUID.randomUUID();
    private static final Instant AGORA = Instant.parse("2026-12-04T15:00:00Z");

    @Test
    void registraComValorEmDuasCasas() {
        Despesa despesa = Despesa.registrar(VIAGEM,
                new DadosDespesa(CategoriaDespesa.HOSPEDAGEM, "Hotel em Anápolis", new BigDecimal("180.5")), AGORA);

        assertThat(despesa.viagemId()).isEqualTo(VIAGEM);
        assertThat(despesa.valor()).isEqualByComparingTo("180.50");
        assertThat(despesa.valor().scale()).isEqualTo(2);
    }

    @Test
    void categoriaOutrosExigeDescricao() {
        assertThatThrownBy(() -> Despesa.registrar(VIAGEM,
                new DadosDespesa(CategoriaDespesa.OUTROS, null, BigDecimal.TEN), AGORA))
                .isInstanceOf(RegraDeNegocioException.class)
                .hasMessageContaining("Outros");
    }

    @Test
    void valorPrecisaSerPositivo() {
        assertThatThrownBy(() -> Despesa.registrar(VIAGEM,
                new DadosDespesa(CategoriaDespesa.PEDAGIO, null, BigDecimal.ZERO), AGORA))
                .isInstanceOf(RegraDeNegocioException.class);
    }
}
