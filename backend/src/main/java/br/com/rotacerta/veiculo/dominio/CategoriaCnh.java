package br.com.rotacerta.veiculo.dominio;

/**
 * Categorias da CNH (Código de Trânsito Brasileiro, art. 143).
 *
 * <p>Para veículos de quatro ou mais rodas as categorias formam uma escada: B (até 3.500 kg e até 8 lugares
 * para passageiros), C (carga acima de 3.500 kg), D (mais de 8 lugares para passageiros) e E (combinações).
 * Cada degrau permite dirigir os de baixo: quem tem D dirige B, C e D (RN11). A letra A (moto) não conta
 * para essa escada; AB, AC, AD e AE valem como B, C, D e E.
 */
public enum CategoriaCnh {
    A(0),
    B(1),
    C(2),
    D(3),
    E(4),
    AB(1),
    AC(2),
    AD(3),
    AE(4);

    private final int degrau;

    CategoriaCnh(int degrau) {
        this.degrau = degrau;
    }

    /** {@code true} se quem tem esta CNH pode dirigir um veículo que exige a categoria informada. */
    public boolean cobre(CategoriaCnh exigida) {
        return degrau >= exigida.degrau;
    }

    /** Só B, C, D e E podem ser exigidas por um veículo da frota (a frota não tem motos). */
    public boolean podeSerExigidaPorVeiculo() {
        return this == B || this == C || this == D || this == E;
    }
}
