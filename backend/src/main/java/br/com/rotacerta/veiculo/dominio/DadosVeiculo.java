package br.com.rotacerta.veiculo.dominio;

import java.math.BigDecimal;
import java.util.Map;

/**
 * Dados editáveis de um veículo.
 *
 * @param consumos consumo médio em km/l para cada combustível aceito (ex.: flex = gasolina + etanol)
 */
public record DadosVeiculo(
        String apelido,
        TipoVeiculo tipo,
        String marca,
        String modelo,
        Integer ano,
        String placa,
        Map<TipoCombustivel, BigDecimal> consumos) {
}
