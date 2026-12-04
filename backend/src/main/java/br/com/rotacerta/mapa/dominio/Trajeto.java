package br.com.rotacerta.mapa.dominio;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/**
 * Trajeto calculado por uma sequência de paradas.
 *
 * @param paradas        locais na ordem informada: o primeiro é a saída
 * @param distanciaKm    distância total pela malha viária, com 2 casas decimais
 * @param duracaoMinutos tempo estimado ao volante, sem trânsito, arredondado para cima
 */
public record Trajeto(List<LocalEncontrado> paradas, BigDecimal distanciaKm, int duracaoMinutos) {

    public Trajeto {
        paradas = List.copyOf(paradas);
    }

    public static Trajeto de(List<LocalEncontrado> paradas, Trecho trecho) {
        BigDecimal km = BigDecimal.valueOf(trecho.distanciaMetros())
                .divide(BigDecimal.valueOf(1000), 2, RoundingMode.HALF_UP);
        int minutos = (int) Math.ceil(trecho.duracaoSegundos() / 60.0);
        return new Trajeto(paradas, km, minutos);
    }
}
