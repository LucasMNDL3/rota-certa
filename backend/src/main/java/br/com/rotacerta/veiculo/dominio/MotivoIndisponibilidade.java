package br.com.rotacerta.veiculo.dominio;

/** Por que o veículo está fora da escala, quando a agenda não sabe disso sozinha (RN30). */
public enum MotivoIndisponibilidade {
    /** Saiu sem viagem marcada no sistema. */
    EM_USO("em uso"),
    MANUTENCAO("em manutenção");

    private final String descricao;

    MotivoIndisponibilidade(String descricao) {
        this.descricao = descricao;
    }

    public String descricao() {
        return descricao;
    }
}
