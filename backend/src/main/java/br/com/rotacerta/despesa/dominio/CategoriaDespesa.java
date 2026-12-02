package br.com.rotacerta.despesa.dominio;

/**
 * Categorias de gasto da jornada. Não existe "abastecimento": o combustível já é
 * estimado a partir da distância das corridas, e contar os dois seria duplicar o gasto (RN10).
 */
public enum CategoriaDespesa {
    ALIMENTACAO("Alimentação"),
    MANUTENCAO("Manutenção"),
    PEDAGIO("Pedágio"),
    ESTACIONAMENTO("Estacionamento"),
    LAVAGEM("Lavagem"),
    CELULAR_INTERNET("Celular e internet"),
    OUTROS("Outros");

    private final String descricao;

    CategoriaDespesa(String descricao) {
        this.descricao = descricao;
    }

    public String descricao() {
        return descricao;
    }
}
