package br.com.rotacerta.mapa.dominio;

import br.com.rotacerta.compartilhado.dominio.RegraDeNegocioException;

/** Ponto geográfico em graus decimais (WGS 84). */
public record Coordenada(double latitude, double longitude) {

    private static final double RAIO_DA_TERRA_METROS = 6_371_000;

    public Coordenada {
        if (latitude < -90 || latitude > 90 || longitude < -180 || longitude > 180) {
            throw new RegraDeNegocioException("Coordenada inválida: " + latitude + ", " + longitude);
        }
    }

    /** Distância em linha reta pela fórmula de Haversine. Não considera ruas, só a curvatura da Terra. */
    public double distanciaEmLinhaRetaMetros(Coordenada outra) {
        double lat1 = Math.toRadians(latitude);
        double lat2 = Math.toRadians(outra.latitude);
        double deltaLat = Math.toRadians(outra.latitude - latitude);
        double deltaLon = Math.toRadians(outra.longitude - longitude);

        double a = Math.sin(deltaLat / 2) * Math.sin(deltaLat / 2)
                + Math.cos(lat1) * Math.cos(lat2) * Math.sin(deltaLon / 2) * Math.sin(deltaLon / 2);
        return 2 * RAIO_DA_TERRA_METROS * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    }
}
