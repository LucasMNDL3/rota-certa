package br.com.rotacerta.conta.aplicacao;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import br.com.rotacerta.compartilhado.dominio.RegraDeNegocioException;
import br.com.rotacerta.compartilhado.excecao.CredenciaisInvalidasException;
import br.com.rotacerta.conta.aplicacao.porta.AdministradorRepositorio;
import br.com.rotacerta.conta.aplicacao.porta.CodificadorDeSenha;
import br.com.rotacerta.conta.aplicacao.porta.GeradorDeToken;
import br.com.rotacerta.conta.dominio.Administrador;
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

    private static final Instant AGORA = Instant.parse("2026-12-04T15:00:00Z");

    @Mock
    private AdministradorRepositorio repositorio;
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
    void criaOAdministradorQuandoNaoExisteERemoveQualquerOutro() {
        when(repositorio.buscarPorEmail("admin@frota.com")).thenReturn(Optional.empty());
        when(codificador.codificar("senha-forte")).thenReturn("$2a$hash");
        when(repositorio.salvar(any())).thenAnswer(chamada -> chamada.getArgument(0));

        Administrador administrador = servico.garantirAdministrador("Lucas", "Admin@Frota.com", "senha-forte");

        assertThat(administrador.email()).isEqualTo("admin@frota.com");
        assertThat(administrador.senhaHash()).isEqualTo("$2a$hash");
        verify(repositorio).excluirTodosExceto(administrador.id());
    }

    @Test
    void naoGravaDeNovoQuandoNomeESenhaNaoMudaram() {
        Administrador existente = Administrador.novo("Lucas", "admin@frota.com", "$2a$hash", AGORA);
        when(repositorio.buscarPorEmail("admin@frota.com")).thenReturn(Optional.of(existente));
        when(codificador.confere("senha-forte", "$2a$hash")).thenReturn(true);

        servico.garantirAdministrador("Lucas", "admin@frota.com", "senha-forte");

        verify(repositorio, never()).salvar(any());
    }

    @Test
    void trocaASenhaQuandoOEnvMudou() {
        Administrador existente = Administrador.novo("Lucas", "admin@frota.com", "$2a$antigo", AGORA);
        when(repositorio.buscarPorEmail("admin@frota.com")).thenReturn(Optional.of(existente));
        when(codificador.confere("senha-nova-123", "$2a$antigo")).thenReturn(false);
        when(codificador.codificar("senha-nova-123")).thenReturn("$2a$novo");
        when(repositorio.salvar(any())).thenAnswer(chamada -> chamada.getArgument(0));

        Administrador atualizado = servico.garantirAdministrador("Lucas", "admin@frota.com", "senha-nova-123");

        assertThat(atualizado.id()).isEqualTo(existente.id());
        assertThat(atualizado.senhaHash()).isEqualTo("$2a$novo");
    }

    @Test
    void recusaSenhaCurtaNaConfiguracao() {
        assertThatThrownBy(() -> servico.garantirAdministrador("Lucas", "admin@frota.com", "123"))
                .isInstanceOf(RegraDeNegocioException.class)
                .hasMessageContaining("ADMIN_SENHA");
    }

    @Test
    void autenticaComEmailSemDiferenciarMaiusculas() {
        Administrador administrador = Administrador.novo("Lucas", "admin@frota.com", "$2a$hash", AGORA);
        when(repositorio.buscarPorEmail("admin@frota.com")).thenReturn(Optional.of(administrador));
        when(codificador.confere("senha-forte", "$2a$hash")).thenReturn(true);
        when(geradorDeToken.gerar(administrador)).thenReturn(new TokenEmitido("jwt", AGORA.plusSeconds(60)));

        SessaoIniciada sessao = servico.autenticar("ADMIN@frota.com", "senha-forte");

        assertThat(sessao.token().valor()).isEqualTo("jwt");
        assertThat(sessao.administrador()).isEqualTo(administrador);
    }

    @Test
    void senhaErradaGeraCredenciaisInvalidas() {
        Administrador administrador = Administrador.novo("Lucas", "admin@frota.com", "$2a$hash", AGORA);
        when(repositorio.buscarPorEmail("admin@frota.com")).thenReturn(Optional.of(administrador));
        when(codificador.confere("errada", "$2a$hash")).thenReturn(false);

        assertThatThrownBy(() -> servico.autenticar("admin@frota.com", "errada"))
                .isInstanceOf(CredenciaisInvalidasException.class);
        verify(geradorDeToken, never()).gerar(any());
    }
}
