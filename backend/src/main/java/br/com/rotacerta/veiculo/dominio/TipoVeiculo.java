package br.com.rotacerta.veiculo.dominio;

/** Tipos de veículo da frota. Caminhão e guincho são veículos pesados para o cálculo de rota. */
public enum TipoVeiculo {
    CARRO("carro", false),
    CAMINHONETE("caminhonete", false),
    VAN("van", false),
    CAMINHAO("caminhão", true),
    GUINCHO("guincho", true);

    private final String descricao;
    private final boolean pesado;

    TipoVeiculo(String descricao, boolean pesado) {
        this.descricao = descricao;
        this.pesado = pesado;
    }

    public String descricao() {
        return descricao;
    }

    /** Veículo de carga pesado: a rota usa o perfil de caminhão do mapa. */
    public boolean pesado() {
        return pesado;
    }
}
