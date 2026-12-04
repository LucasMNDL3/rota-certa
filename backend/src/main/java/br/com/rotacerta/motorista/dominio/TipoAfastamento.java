package br.com.rotacerta.motorista.dominio;

/** Motivo do afastamento do motorista (RF04). */
public enum TipoAfastamento {
    FERIAS("férias"),
    ATESTADO("atestado"),
    FOLGA("folga"),
    LICENCA("licença"),
    OUTRO("outro motivo");

    private final String descricao;

    TipoAfastamento(String descricao) {
        this.descricao = descricao;
    }

    public String descricao() {
        return descricao;
    }
}
