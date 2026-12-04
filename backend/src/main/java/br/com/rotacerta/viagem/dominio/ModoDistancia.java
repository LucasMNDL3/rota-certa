package br.com.rotacerta.viagem.dominio;

/** Como a distância da viagem foi obtida. */
public enum ModoDistancia {
    /** Calculada pela API de mapas a partir dos endereços (RF08). */
    ROTA_CALCULADA,
    /** Informada pelo administrador (RF10). */
    MANUAL
}
