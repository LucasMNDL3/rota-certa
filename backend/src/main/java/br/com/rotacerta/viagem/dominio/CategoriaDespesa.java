package br.com.rotacerta.viagem.dominio;

/**
 * Categorias de gasto da viagem. Não existe "abastecimento": o combustível já é estimado a partir
 * da distância, e contar os dois seria duplicar o gasto (RN27).
 */
public enum CategoriaDespesa {
    ALIMENTACAO("Alimentação"),
    HOSPEDAGEM("Hospedagem"),
    PEDAGIO("Pedágio"),
    ESTACIONAMENTO("Estacionamento"),
    MANUTENCAO("Manutenção"),
    LAVAGEM("Lavagem"),
    OUTROS("Outros");

    private final String descricao;

    CategoriaDespesa(String descricao) {
        this.descricao = descricao;
    }

    public String descricao() {
        return descricao;
    }
}
