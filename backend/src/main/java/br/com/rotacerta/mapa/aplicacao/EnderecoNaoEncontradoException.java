package br.com.rotacerta.mapa.aplicacao;

import br.com.rotacerta.compartilhado.dominio.RegraDeNegocioException;

/** O provedor de mapas não encontrou o endereço ou não conseguiu traçar uma rota. HTTP 422. */
public class EnderecoNaoEncontradoException extends RegraDeNegocioException {

    public EnderecoNaoEncontradoException(String mensagem) {
        super(mensagem);
    }

    public static EnderecoNaoEncontradoException para(String endereco) {
        return new EnderecoNaoEncontradoException(("Não encontramos o local \"%s\". Inclua a cidade e o estado "
                + "(ex.: Anápolis, GO) ou informe a distância manualmente.").formatted(endereco));
    }
}
