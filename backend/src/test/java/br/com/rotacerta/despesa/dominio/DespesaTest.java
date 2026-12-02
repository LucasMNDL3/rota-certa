package br.com.rotacerta.despesa.dominio;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import br.com.rotacerta.compartilhado.dominio.RegraDeNegocioException;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class DespesaTest {

    private static final Instant AGORA = Instant.parse("2026-12-02T15:00:00Z");

    private static Despesa registrar(CategoriaDespesa categoria, String descricao, String valor) {
        return Despesa.registrar(UUID.randomUUID(), UUID.randomUUID(),
                new DadosDespesa(categoria, descricao, new BigDecimal(valor)), AGORA);
    }

    @Test
    void registraComValorEmDuasCasas() {
        Despesa despesa = registrar(CategoriaDespesa.ALIMENTACAO, "Marmita", "25");

        assertThat(despesa.valor()).isEqualByComparingTo("25.00");
        assertThat(despesa.valor().scale()).isEqualTo(2);
    }

    @Test
    void categoriaOutrosExigeDescricao() {
        assertThatThrownBy(() -> registrar(CategoriaDespesa.OUTROS, "  ", "10"))
                .isInstanceOf(RegraDeNegocioException.class)
                .hasMessageContaining("Outros");

        assertThat(registrar(CategoriaDespesa.OUTROS, "Capa de chuva", "10").descricao()).isEqualTo("Capa de chuva");
    }

    @Test
    void rejeitaValorZero() {
        assertThatThrownBy(() -> registrar(CategoriaDespesa.PEDAGIO, null, "0"))
                .isInstanceOf(RegraDeNegocioException.class)
                .hasMessageContaining("maior que zero");
    }
}
