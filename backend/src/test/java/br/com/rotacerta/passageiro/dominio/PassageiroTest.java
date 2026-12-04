package br.com.rotacerta.passageiro.dominio;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import br.com.rotacerta.compartilhado.dominio.RegraDeNegocioException;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class PassageiroTest {

    private static final Instant AGORA = Instant.parse("2026-12-04T15:00:00Z");

    @Test
    void guardaDocumentoSoComLetrasENumeros() {
        Passageiro passageiro = Passageiro.cadastrar(new DadosPassageiro("Maria", "123.456.789-09", null), AGORA);

        assertThat(passageiro.documento()).isEqualTo("12345678909");
        assertThat(Passageiro.normalizarDocumento("mg-12.345.678")).isEqualTo("MG12345678");
    }

    @Test
    void documentoEhOpcional() {
        assertThat(Passageiro.cadastrar(new DadosPassageiro("Maria", "  ", null), AGORA).documento()).isNull();
    }

    @Test
    void documentoSemLetrasNemNumerosEhInvalido() {
        assertThatThrownBy(() -> Passageiro.cadastrar(new DadosPassageiro("Maria", "--", null), AGORA))
                .isInstanceOf(RegraDeNegocioException.class);
    }

    @Test
    void desativadoNaoEntraEmViagem() {
        Passageiro passageiro = Passageiro.cadastrar(new DadosPassageiro("Maria", null, null), AGORA);
        passageiro.desativar();

        assertThatThrownBy(passageiro::garantirAtivo)
                .isInstanceOf(RegraDeNegocioException.class)
                .hasMessage("O passageiro Maria está desativado.");
    }
}
