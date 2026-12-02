package br.com.rotacerta.veiculo.dominio;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * Dados editáveis de um veículo.
 *
 * @param consumos      consumo médio em km/l para cada combustível aceito (ex.: flex = gasolina + etanol)
 * @param itensDesgaste o que o veículo gasta com o uso (pneus, óleo, desvalorização...); pode ser vazio
 */
public record DadosVeiculo(
        String apelido,
        TipoVeiculo tipo,
        String marca,
        String modelo,
        Integer ano,
        String placa,
        Map<TipoCombustivel, BigDecimal> consumos,
        List<ItemDeDesgaste> itensDesgaste) {

    /** Veículo sem itens de desgaste cadastrados. */
    public DadosVeiculo(String apelido, TipoVeiculo tipo, String marca, String modelo, Integer ano, String placa,
                        Map<TipoCombustivel, BigDecimal> consumos) {
        this(apelido, tipo, marca, modelo, ano, placa, consumos, List.of());
    }
}
