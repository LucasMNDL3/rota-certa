package br.com.rotacerta.conta.aplicacao.porta;

import br.com.rotacerta.conta.aplicacao.TokenEmitido;
import br.com.rotacerta.conta.dominio.Entregador;

/** Porta de saída para emitir o token de acesso de um entregador autenticado. */
public interface GeradorDeToken {

    TokenEmitido gerar(Entregador entregador);
}
