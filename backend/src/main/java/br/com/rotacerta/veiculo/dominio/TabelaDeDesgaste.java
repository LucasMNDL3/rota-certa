package br.com.rotacerta.veiculo.dominio;

import br.com.rotacerta.compartilhado.dominio.RegraDeNegocioException;
import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Custo médio de desgaste por km para cada tipo de veículo (RN16, ADR 0009).
 * Cobre manutenção (óleo, revisões, freios, relação), pneus e desvalorização.
 * Não cobre custos que dependem do tempo, como seguro e IPVA.
 *
 * @param motoPorKm  média para motos, em reais por km
 * @param carroPorKm média para carros, em reais por km
 */
public record TabelaDeDesgaste(BigDecimal motoPorKm, BigDecimal carroPorKm) {

    static final BigDecimal MAXIMO_POR_KM = new BigDecimal("100");
    static final int ESCALA = 4;

    public TabelaDeDesgaste {
        motoPorKm = validar(motoPorKm, "moto");
        carroPorKm = validar(carroPorKm, "carro");
    }

    public BigDecimal porKm(TipoVeiculo tipo) {
        return switch (tipo) {
            case MOTO -> motoPorKm;
            case CARRO -> carroPorKm;
        };
    }

    private static BigDecimal validar(BigDecimal valor, String tipo) {
        if (valor == null || valor.signum() < 0 || valor.compareTo(MAXIMO_POR_KM) > 0) {
            throw new RegraDeNegocioException(
                    "A média de desgaste para " + tipo + " deve estar entre R$ 0 e R$ 100 por km.");
        }
        return valor.setScale(ESCALA, RoundingMode.HALF_UP);
    }
}
