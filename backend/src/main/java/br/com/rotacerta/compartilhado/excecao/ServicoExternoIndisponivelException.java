package br.com.rotacerta.compartilhado.excecao;

/** Um serviço externo (ex.: API de mapas) falhou, demorou demais ou está sem cota. HTTP 503. */
public class ServicoExternoIndisponivelException extends RuntimeException {

    public ServicoExternoIndisponivelException(String mensagem) {
        super(mensagem);
    }

    public ServicoExternoIndisponivelException(String mensagem, Throwable causa) {
        super(mensagem, causa);
    }
}
