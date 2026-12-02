package br.com.rotacerta.conta.aplicacao.porta;

/** Porta de saída para gerar e conferir hashes de senha. */
public interface CodificadorDeSenha {

    String codificar(String senha);

    boolean confere(String senha, String hash);
}
