package br.com.rotacerta.compartilhado.excecao;

/**
 * E-mail ou senha incorretos. HTTP 401.
 * A mensagem é a mesma nos dois casos, para não revelar quais e-mails estão cadastrados.
 */
public class CredenciaisInvalidasException extends RuntimeException {

    public CredenciaisInvalidasException() {
        super("E-mail ou senha incorretos.");
    }
}
