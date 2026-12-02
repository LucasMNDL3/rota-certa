package br.com.rotacerta.conta.aplicacao;

import java.time.Instant;

/** Token de acesso emitido para o entregador e o momento em que ele expira. */
public record TokenEmitido(String valor, Instant expiraEm) {
}
