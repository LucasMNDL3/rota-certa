package br.com.rotacerta.conta.dominio;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import br.com.rotacerta.compartilhado.dominio.RegraDeNegocioException;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class AdministradorTest {

    private static final Instant AGORA = Instant.parse("2026-12-04T15:00:00Z");

    @Test
    void normalizaEmailParaMinusculas() {
        Administrador administrador = Administrador.novo(" Lucas ", "  Lucas@Exemplo.COM ", "hash", AGORA);

        assertThat(administrador.email()).isEqualTo("lucas@exemplo.com");
        assertThat(administrador.nome()).isEqualTo("Lucas");
    }

    @ParameterizedTest
    @ValueSource(strings = {"sem-arroba", "@exemplo.com", "lucas@"})
    void rejeitaEmailInvalido(String email) {
        assertThatThrownBy(() -> Administrador.novo("Lucas", email, "hash", AGORA))
                .isInstanceOf(RegraDeNegocioException.class)
                .hasMessageContaining("e-mail");
    }

    @Test
    void trocaNomeESenhaMantendoIdEEmail() {
        Administrador original = Administrador.novo("Lucas", "lucas@exemplo.com", "hash-antigo", AGORA);

        Administrador atualizado = original.comCredenciais("Lucas Mendes", "hash-novo");

        assertThat(atualizado.id()).isEqualTo(original.id());
        assertThat(atualizado.email()).isEqualTo("lucas@exemplo.com");
        assertThat(atualizado.nome()).isEqualTo("Lucas Mendes");
        assertThat(atualizado.senhaHash()).isEqualTo("hash-novo");
    }
}
