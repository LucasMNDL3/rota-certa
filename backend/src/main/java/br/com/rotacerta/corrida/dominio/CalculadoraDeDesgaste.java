package br.com.rotacerta.corrida.dominio;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Custo de desgaste da corrida (RN17): {@code desgaste = distância × custo de desgaste por km},
 * arredondado para 2 casas (half-up). A taxa por km já vem do veículo com 4 casas (RN16).
 */
public final class CalculadoraDeDesgaste {

    private CalculadoraDeDesgaste() {
    }

    public static BigDecimal calcular(BigDecimal distanciaKm, BigDecimal custoDesgastePorKm) {
        if (distanciaKm == null || custoDesgastePorKm == null || custoDesgastePorKm.signum() == 0) {
            return BigDecimal.ZERO.setScale(2);
        }
        return distanciaKm.multiply(custoDesgastePorKm).setScale(2, RoundingMode.HALF_UP);
    }
}
