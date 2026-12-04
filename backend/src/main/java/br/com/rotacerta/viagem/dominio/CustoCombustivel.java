package br.com.rotacerta.viagem.dominio;

import java.math.BigDecimal;

/**
 * Resultado do cálculo de combustível de uma viagem.
 *
 * @param litros litros consumidos, com 3 casas decimais
 * @param valor  custo em reais, com 2 casas decimais
 */
public record CustoCombustivel(BigDecimal litros, BigDecimal valor) {
}
