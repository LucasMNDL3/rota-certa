package br.com.rotacerta.veiculo.dominio;

public enum TipoCombustivel {
    GASOLINA("gasolina"),
    ETANOL("etanol"),
    DIESEL("diesel"),
    /** Consumo de GNV é informado em km por m³. */
    GNV("GNV");

    private final String descricao;

    TipoCombustivel(String descricao) {
        this.descricao = descricao;
    }

    public String descricao() {
        return descricao;
    }
}
