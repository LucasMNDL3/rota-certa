package br.com.rotacerta.conta.aplicacao;

import br.com.rotacerta.compartilhado.dominio.RegraDeNegocioException;
import br.com.rotacerta.compartilhado.excecao.ConflitoException;
import br.com.rotacerta.compartilhado.excecao.CredenciaisInvalidasException;
import br.com.rotacerta.compartilhado.excecao.RecursoNaoEncontradoException;
import br.com.rotacerta.conta.aplicacao.porta.CodificadorDeSenha;
import br.com.rotacerta.conta.aplicacao.porta.EntregadorRepositorio;
import br.com.rotacerta.conta.aplicacao.porta.GeradorDeToken;
import br.com.rotacerta.conta.dominio.Entregador;
import java.time.Clock;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Casos de uso de conta: cadastro (RF01), login (RF02) e consulta do próprio perfil. */
@Service
public class ContaServico {

    static final int TAMANHO_MINIMO_SENHA = 8;
    /** Limite do BCrypt: bytes além de 72 são ignorados. */
    static final int TAMANHO_MAXIMO_SENHA = 72;

    private final EntregadorRepositorio repositorio;
    private final CodificadorDeSenha codificador;
    private final GeradorDeToken geradorDeToken;
    private final Clock relogio;

    public ContaServico(EntregadorRepositorio repositorio, CodificadorDeSenha codificador,
                        GeradorDeToken geradorDeToken, Clock relogio) {
        this.repositorio = repositorio;
        this.codificador = codificador;
        this.geradorDeToken = geradorDeToken;
        this.relogio = relogio;
    }

    /** Cria a conta e já devolve um token, para o entregador não precisar fazer login em seguida. */
    @Transactional
    public SessaoIniciada registrar(String nome, String email, String senha) {
        validarSenha(senha);
        String emailNormalizado = Entregador.normalizarEmail(email);
        if (repositorio.existeComEmail(emailNormalizado)) {
            throw new ConflitoException("Já existe uma conta com este e-mail.");
        }

        Entregador entregador = repositorio.salvar(
                Entregador.novo(nome, emailNormalizado, codificador.codificar(senha), relogio.instant()));
        return new SessaoIniciada(entregador, geradorDeToken.gerar(entregador));
    }

    @Transactional(readOnly = true)
    public SessaoIniciada autenticar(String email, String senha) {
        Entregador entregador = repositorio.buscarPorEmail(Entregador.normalizarEmail(email))
                .filter(encontrado -> senha != null && codificador.confere(senha, encontrado.senhaHash()))
                .orElseThrow(CredenciaisInvalidasException::new);
        return new SessaoIniciada(entregador, geradorDeToken.gerar(entregador));
    }

    @Transactional(readOnly = true)
    public Entregador buscar(UUID id) {
        return repositorio.buscarPorId(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Entregador"));
    }

    private static void validarSenha(String senha) {
        if (senha == null || senha.length() < TAMANHO_MINIMO_SENHA || senha.length() > TAMANHO_MAXIMO_SENHA) {
            throw new RegraDeNegocioException(
                    "A senha deve ter entre " + TAMANHO_MINIMO_SENHA + " e " + TAMANHO_MAXIMO_SENHA + " caracteres.");
        }
    }
}
