package br.com.rotacerta.conta.dominio;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import br.com.rotacerta.compartilhado.dominio.RegraDeNegocioException;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class EntregadorTest {

    private static final Instant AGORA = Instant.parse("2026-12-02T15:00:00Z");

    @Test
    void normalizaEmailParaMinusculas() {
        Entregador entregador = Entregador.novo(" Lucas ", "  Lucas@Exemplo.COM ", "hash", AGORA);

        assertThat(entregador.email()).isEqualTo("lucas@exemplo.com");
        assertThat(entregador.nome()).isEqualTo("Lucas");
    }

    @ParameterizedTest
    @ValueSource(strings = {"sem-arroba", "@exemplo.com", "lucas@"})
    void rejeitaEmailInvalido(String email) {
        assertThatThrownBy(() -> Entregador.novo("Lucas", email, "hash", AGORA))
                .isInstanceOf(RegraDeNegocioException.class)
                .hasMessageContaining("e-mail");
    }
}
