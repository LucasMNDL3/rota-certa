package br.com.rotacerta.mapa.adaptador.ors;

import br.com.rotacerta.mapa.dominio.Coordenada;
import br.com.rotacerta.mapa.dominio.LocalEncontrado;
import br.com.rotacerta.mapa.dominio.Trecho;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Formato das respostas do OpenRouteService, só com os campos que o sistema usa.
 * Ficam isolados aqui para que mudanças na API externa não vazem para o domínio.
 */
final class RespostasOrs {

    private RespostasOrs() {
    }

    /** Resposta GeoJSON de /geocode/search e /geocode/autocomplete. */
    @JsonIgnoreProperties(ignoreUnknown = true)
    record Geocodificacao(List<Feature> features) {

        List<LocalEncontrado> locais() {
            if (features == null) {
                return List.of();
            }
            return features.stream()
                    .map(Feature::paraLocal)
                    .flatMap(Optional::stream)
                    .toList();
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Feature(Geometria geometry, Propriedades properties) {

        /** GeoJSON usa a ordem [longitude, latitude]. */
        Optional<LocalEncontrado> paraLocal() {
            if (geometry == null || geometry.coordinates() == null || geometry.coordinates().size() < 2
                    || properties == null || properties.label() == null) {
                return Optional.empty();
            }
            List<Double> lonLat = geometry.coordinates();
            if (lonLat.stream().anyMatch(Objects::isNull)) {
                return Optional.empty();
            }
            return Optional.of(new LocalEncontrado(properties.label(), new Coordenada(lonLat.get(1), lonLat.get(0))));
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Geometria(List<Double> coordinates) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Propriedades(String label) {
    }

    /** Resposta JSON de POST /v2/directions/{perfil}. */
    @JsonIgnoreProperties(ignoreUnknown = true)
    record Rotas(List<Rota> routes) {

        Optional<Trecho> primeiroTrecho() {
            if (routes == null || routes.isEmpty() || routes.get(0).summary() == null) {
                return Optional.empty();
            }
            Resumo resumo = routes.get(0).summary();
            // O ORS omite os campos quando o valor é zero.
            double distancia = resumo.distance() == null ? 0 : resumo.distance();
            double duracao = resumo.duration() == null ? 0 : resumo.duration();
            return Optional.of(new Trecho(distancia, duracao));
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Rota(Resumo summary) {
    }

    /** Distância em metros e duração em segundos. */
    @JsonIgnoreProperties(ignoreUnknown = true)
    record Resumo(Double distance, Double duration) {
    }
}
