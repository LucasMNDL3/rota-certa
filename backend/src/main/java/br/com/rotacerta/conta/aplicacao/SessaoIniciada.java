package br.com.rotacerta.conta.aplicacao;

import br.com.rotacerta.conta.dominio.Administrador;

/** Resultado de um login bem-sucedido. */
public record SessaoIniciada(Administrador administrador, TokenEmitido token) {
}
