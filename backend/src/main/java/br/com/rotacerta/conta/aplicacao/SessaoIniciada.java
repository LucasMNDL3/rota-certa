package br.com.rotacerta.conta.aplicacao;

import br.com.rotacerta.conta.dominio.Entregador;

/** Resultado de um cadastro ou login bem-sucedido. */
public record SessaoIniciada(Entregador entregador, TokenEmitido token) {
}
