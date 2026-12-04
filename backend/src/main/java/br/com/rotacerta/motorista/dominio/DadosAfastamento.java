package br.com.rotacerta.motorista.dominio;

import java.time.LocalDate;

/**
 * Dados editáveis de um afastamento.
 *
 * @param inicio primeiro dia afastado
 * @param fim    último dia afastado (inclusive)
 */
public record DadosAfastamento(TipoAfastamento tipo, LocalDate inicio, LocalDate fim, String observacao) {
}
