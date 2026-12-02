package br.com.rotacerta.corrida.dominio;

/** Como a distância da corrida foi obtida. */
public enum ModoDistancia {
    /** Calculada pela API de mapas a partir dos endereços (RF07). */
    ROTA_CALCULADA,
    /** Informada pelo entregador (RF08). */
    MANUAL
}
