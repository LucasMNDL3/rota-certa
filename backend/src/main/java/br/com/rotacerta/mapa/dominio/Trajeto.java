package br.com.rotacerta.mapa.dominio;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Trajeto calculado entre dois endereços.
 *
 * @param distanciaKm    distância pela malha viária, com 2 casas decimais
 * @param duracaoMinutos tempo estimado sem trânsito, arredondado para cima
 */
public record Trajeto(LocalEncontrado origem, LocalEncontrado destino, BigDecimal distanciaKm, int duracaoMinutos) {

    public static Trajeto de(LocalEncontrado origem, LocalEncontrado destino, Trecho trecho) {
        BigDecimal km = BigDecimal.valueOf(trecho.distanciaMetros())
                .divide(BigDecimal.valueOf(1000), 2, RoundingMode.HALF_UP);
        int minutos = (int) Math.ceil(trecho.duracaoSegundos() / 60.0);
        return new Trajeto(origem, destino, km, minutos);
    }
}
