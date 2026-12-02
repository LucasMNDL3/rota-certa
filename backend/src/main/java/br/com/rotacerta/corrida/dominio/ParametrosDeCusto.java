package br.com.rotacerta.corrida.dominio;

import br.com.rotacerta.compartilhado.dominio.Validar;
import br.com.rotacerta.veiculo.dominio.TipoCombustivel;
import java.math.BigDecimal;

/**
 * Valores usados no cálculo do combustível. São copiados para a corrida no momento do registro
 * (snapshot) e nunca mudam depois, mesmo que o veículo ou a jornada sejam editados (RN08, ADR 0005).
 */
public record ParametrosDeCusto(TipoCombustivel combustivel, BigDecimal precoLitro, BigDecimal consumoKmPorLitro) {

    static final BigDecimal PRECO_MAXIMO_LITRO = new BigDecimal("50");
    static final BigDecimal CONSUMO_MAXIMO = new BigDecimal("100");

    public ParametrosDeCusto {
        Validar.obrigatorio(combustivel, "combustível");
        precoLitro = Validar.positivo(precoLitro, "preço do litro", PRECO_MAXIMO_LITRO, 3);
        consumoKmPorLitro = Validar.positivo(consumoKmPorLitro, "consumo", CONSUMO_MAXIMO, 2);
    }
}
