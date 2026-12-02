package br.com.rotacerta.compartilhado.dominio;

/**
 * Lançada quando uma regra de negócio é violada. A API responde com HTTP 422.
 * A mensagem é exibida diretamente ao usuário, então deve ser clara e em português.
 */
public class RegraDeNegocioException extends RuntimeException {

    public RegraDeNegocioException(String mensagem) {
        super(mensagem);
    }
}
