package br.com.rotacerta.corrida.dominio;

import br.com.rotacerta.compartilhado.dominio.RegraDeNegocioException;
import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Regra central do sistema (RN07):
 *
 * <pre>
 * litros = distância ÷ consumo                  (3 casas, half-up)
 * custo  = distância × preço do litro ÷ consumo  (2 casas, half-up)
 * </pre>
 *
 * O custo é calculado a partir do valor exato, e não dos litros já arredondados, para não acumular
 * erro de arredondamento. Ver docs/adr/0006.
 */
public final class CalculadoraDeCombustivel {

    static final int ESCALA_LITROS = 3;
    static final int ESCALA_REAIS = 2;

    private CalculadoraDeCombustivel() {
    }

    public static CustoCombustivel calcular(BigDecimal distanciaKm, ParametrosDeCusto parametros) {
        return calcular(distanciaKm, parametros.consumoKmPorLitro(), parametros.precoLitro());
    }

    public static CustoCombustivel calcular(BigDecimal distanciaKm, BigDecimal consumoKmPorLitro, BigDecimal precoLitro) {
        exigirPositivo(distanciaKm, "distância");
        exigirPositivo(consumoKmPorLitro, "consumo");
        exigirPositivo(precoLitro, "preço do litro");

        BigDecimal litros = distanciaKm.divide(consumoKmPorLitro, ESCALA_LITROS, RoundingMode.HALF_UP);
        BigDecimal valor = distanciaKm.multiply(precoLitro).divide(consumoKmPorLitro, ESCALA_REAIS, RoundingMode.HALF_UP);
        return new CustoCombustivel(litros, valor);
    }

    private static void exigirPositivo(BigDecimal valor, String campo) {
        if (valor == null || valor.signum() <= 0) {
            throw new RegraDeNegocioException("O campo \"" + campo + "\" deve ser maior que zero.");
        }
    }
}
