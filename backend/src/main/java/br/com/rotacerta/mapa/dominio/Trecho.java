package br.com.rotacerta.mapa.dominio;

/** Distância e duração de uma rota, como devolvidas pelo provedor. */
public record Trecho(double distanciaMetros, double duracaoSegundos) {
}
