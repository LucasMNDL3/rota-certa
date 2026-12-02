package br.com.rotacerta.compartilhado.excecao;

/** A operação conflita com um dado existente (ex.: e-mail já cadastrado). HTTP 409. */
public class ConflitoException extends RuntimeException {

    public ConflitoException(String mensagem) {
        super(mensagem);
    }
}
