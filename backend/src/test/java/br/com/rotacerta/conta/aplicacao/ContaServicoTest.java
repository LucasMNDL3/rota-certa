package br.com.rotacerta.conta.aplicacao;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import br.com.rotacerta.compartilhado.dominio.RegraDeNegocioException;
import br.com.rotacerta.compartilhado.excecao.ConflitoException;
import br.com.rotacerta.compartilhado.excecao.CredenciaisInvalidasException;
import br.com.rotacerta.conta.aplicacao.porta.CodificadorDeSenha;
import br.com.rotacerta.conta.aplicacao.porta.EntregadorRepositorio;
import br.com.rotacerta.conta.aplicacao.porta.GeradorDeToken;
import br.com.rotacerta.conta.dominio.Entregador;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ContaServicoTest {

    private static final Instant AGORA = Instant.parse("2026-12-02T15:00:00Z");

    @Mock
    private EntregadorRepositorio repositorio;
    @Mock
    private CodificadorDeSenha codificador;
    @Mock
    private GeradorDeToken geradorDeToken;

    private ContaServico servico;

    @BeforeEach
    void configurar() {
        servico = new ContaServico(repositorio, codificador, geradorDeToken, Clock.fixed(AGORA, ZoneOffset.UTC));
    }

    @Test
    void registraComEmailNormalizadoESenhaCodificada() {
        when(repositorio.existeComEmail("lucas@exemplo.com")).thenReturn(false);
        when(codificador.codificar("senha-forte")).thenReturn("$2a$hash");
        when(repositorio.salvar(any())).thenAnswer(chamada -> chamada.getArgument(0));
        when(geradorDeToken.gerar(any())).thenReturn(new TokenEmitido("jwt", AGORA.plusSeconds(60)));

        SessaoIniciada sessao = servico.registrar("Lucas", "Lucas@Exemplo.com", "senha-forte");

        assertThat(sessao.entregador().email()).isEqualTo("lucas@exemplo.com");
        assertThat(sessao.entregador().senhaHash()).isEqualTo("$2a$hash");
        assertThat(sessao.token().valor()).isEqualTo("jwt");
    }

    @Test
    void naoPermiteEmailDuplicado() {
        when(repositorio.existeComEmail("lucas@exemplo.com")).thenReturn(true);

        assertThatThrownBy(() -> servico.registrar("Lucas", "LUCAS@exemplo.com", "senha-forte"))
                .isInstanceOf(ConflitoException.class);
        verify(repositorio, never()).salvar(any());
    }

    @Test
    void rejeitaSenhaCurta() {
        assertThatThrownBy(() -> servico.registrar("Lucas", "lucas@exemplo.com", "1234567"))
                .isInstanceOf(RegraDeNegocioException.class)
                .hasMessageContaining("8");
    }

    @Test
    void loginComSenhaErradaFalhaSemDizerOMotivo() {
        Entregador entregador = Entregador.novo("Lucas", "lucas@exemplo.com", "$2a$hash", AGORA);
        when(repositorio.buscarPorEmail("lucas@exemplo.com")).thenReturn(Optional.of(entregador));
        when(codificador.confere("errada", "$2a$hash")).thenReturn(false);

        assertThatThrownBy(() -> servico.autenticar("lucas@exemplo.com", "errada"))
                .isInstanceOf(CredenciaisInvalidasException.class)
                .hasMessage("E-mail ou senha incorretos.");
    }

    @Test
    void loginComEmailInexistenteFalhaComAMesmaMensagem() {
        when(repositorio.buscarPorEmail("ninguem@exemplo.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> servico.autenticar("ninguem@exemplo.com", "qualquer"))
                .isInstanceOf(CredenciaisInvalidasException.class)
                .hasMessage("E-mail ou senha incorretos.");
    }
}
