package br.com.rotacerta.compartilhado.excecao;

/** Recurso inexistente. HTTP 404. */
public class RecursoNaoEncontradoException extends RuntimeException {

    public RecursoNaoEncontradoException(String recurso) {
        super(recurso + " não encontrado(a).");
    }
}
