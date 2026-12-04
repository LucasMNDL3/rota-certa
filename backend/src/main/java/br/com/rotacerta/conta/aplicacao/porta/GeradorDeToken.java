package br.com.rotacerta.conta.aplicacao.porta;

import br.com.rotacerta.conta.aplicacao.TokenEmitido;
import br.com.rotacerta.conta.dominio.Administrador;

/** Porta de saída para emitir o token de acesso do administrador autenticado. */
public interface GeradorDeToken {

    TokenEmitido gerar(Administrador administrador);
}
