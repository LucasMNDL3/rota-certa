package br.com.rotacerta.viagem.dominio;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Desgaste do veículo na viagem (RN25): {@code desgaste = distância × média de desgaste por km do tipo
 * do veículo}, arredondado para 2 casas (half-up).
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
