package br.com.rotacerta.compartilhado.excecao;

/**
 * Recurso inexistente ou pertencente a outro entregador. A API responde com HTTP 404
 * nos dois casos, para não revelar a existência de dados de terceiros (RN02).
 */
public class RecursoNaoEncontradoException extends RuntimeException {

    public RecursoNaoEncontradoException(String recurso) {
        super(recurso + " não encontrado(a).");
    }
}
