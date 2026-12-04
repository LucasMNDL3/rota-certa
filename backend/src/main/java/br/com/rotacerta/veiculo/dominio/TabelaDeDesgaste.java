package br.com.rotacerta.veiculo.dominio;

import br.com.rotacerta.compartilhado.dominio.RegraDeNegocioException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;

/**
 * Custo médio de desgaste por km para cada tipo de veículo (RN25, ADR 0013).
 * Cobre manutenção, pneus e desvalorização. Não cobre custos que dependem do tempo, como seguro e IPVA.
 */
public final class TabelaDeDesgaste {

    static final BigDecimal MAXIMO_POR_KM = new BigDecimal("100");
    static final int ESCALA = 4;

    private final Map<TipoVeiculo, BigDecimal> mediasPorKm;

    /** @param mediasPorKm média em reais por km; todo tipo de veículo precisa ter a sua */
    public TabelaDeDesgaste(Map<TipoVeiculo, BigDecimal> mediasPorKm) {
        Map<TipoVeiculo, BigDecimal> validadas = new EnumMap<>(TipoVeiculo.class);
        for (TipoVeiculo tipo : TipoVeiculo.values()) {
            BigDecimal valor = mediasPorKm == null ? null : mediasPorKm.get(tipo);
            if (valor == null || valor.signum() < 0 || valor.compareTo(MAXIMO_POR_KM) > 0) {
                throw new RegraDeNegocioException(
                        "A média de desgaste para " + tipo.descricao() + " deve estar entre R$ 0 e R$ 100 por km.");
            }
            validadas.put(tipo, valor.setScale(ESCALA, RoundingMode.HALF_UP));
        }
        this.mediasPorKm = Collections.unmodifiableMap(validadas);
    }

    public BigDecimal porKm(TipoVeiculo tipo) {
        return mediasPorKm.get(tipo);
    }

    public Map<TipoVeiculo, BigDecimal> medias() {
        return mediasPorKm;
    }
}
