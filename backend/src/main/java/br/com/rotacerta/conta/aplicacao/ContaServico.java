package br.com.rotacerta.conta.aplicacao;

import br.com.rotacerta.compartilhado.dominio.RegraDeNegocioException;
import br.com.rotacerta.compartilhado.excecao.CredenciaisInvalidasException;
import br.com.rotacerta.compartilhado.excecao.RecursoNaoEncontradoException;
import br.com.rotacerta.conta.aplicacao.porta.AdministradorRepositorio;
import br.com.rotacerta.conta.aplicacao.porta.CodificadorDeSenha;
import br.com.rotacerta.conta.aplicacao.porta.GeradorDeToken;
import br.com.rotacerta.conta.dominio.Administrador;
import java.time.Clock;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Casos de uso de conta: login do administrador (RF01) e manutenção do administrador único (RN01). */
@Service
public class ContaServico {

    static final int TAMANHO_MINIMO_SENHA = 8;
    /** Limite do BCrypt: bytes além de 72 são ignorados. */
    static final int TAMANHO_MAXIMO_SENHA = 72;

    private final AdministradorRepositorio repositorio;
    private final CodificadorDeSenha codificador;
    private final GeradorDeToken geradorDeToken;
    private final Clock relogio;

    public ContaServico(AdministradorRepositorio repositorio, CodificadorDeSenha codificador,
                        GeradorDeToken geradorDeToken, Clock relogio) {
        this.repositorio = repositorio;
        this.codificador = codificador;
        this.geradorDeToken = geradorDeToken;
        this.relogio = relogio;
    }

    /**
     * Garante que o administrador configurado exista com o nome e a senha informados e que seja o único.
     * Chamado na inicialização: a senha do {@code .env} é sempre a que vale (ADR 0012).
     */
    @Transactional
    public Administrador garantirAdministrador(String nome, String email, String senha) {
        validarSenha(senha);
        String emailNormalizado = Administrador.normalizarEmail(email);

        Administrador administrador = repositorio.buscarPorEmail(emailNormalizado)
                .map(existente -> atualizarSeMudou(existente, nome, senha))
                .orElseGet(() -> repositorio.salvar(
                        Administrador.novo(nome, emailNormalizado, codificador.codificar(senha), relogio.instant())));
        repositorio.excluirTodosExceto(administrador.id());
        return administrador;
    }

    @Transactional(readOnly = true)
    public SessaoIniciada autenticar(String email, String senha) {
        Administrador administrador = repositorio.buscarPorEmail(Administrador.normalizarEmail(email))
                .filter(encontrado -> senha != null && codificador.confere(senha, encontrado.senhaHash()))
                .orElseThrow(CredenciaisInvalidasException::new);
        return new SessaoIniciada(administrador, geradorDeToken.gerar(administrador));
    }

    @Transactional(readOnly = true)
    public Administrador buscar(UUID id) {
        return repositorio.buscarPorId(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Administrador"));
    }

    private Administrador atualizarSeMudou(Administrador existente, String nome, String senha) {
        boolean mesmaSenha = codificador.confere(senha, existente.senhaHash());
        if (mesmaSenha && existente.nome().equals(nome == null ? null : nome.strip())) {
            return existente;
        }
        String hash = mesmaSenha ? existente.senhaHash() : codificador.codificar(senha);
        return repositorio.salvar(existente.comCredenciais(nome, hash));
    }

    private static void validarSenha(String senha) {
        if (senha == null || senha.length() < TAMANHO_MINIMO_SENHA || senha.length() > TAMANHO_MAXIMO_SENHA) {
            throw new RegraDeNegocioException("A senha do administrador (ADMIN_SENHA) deve ter entre "
                    + TAMANHO_MINIMO_SENHA + " e " + TAMANHO_MAXIMO_SENHA + " caracteres.");
        }
    }
}
