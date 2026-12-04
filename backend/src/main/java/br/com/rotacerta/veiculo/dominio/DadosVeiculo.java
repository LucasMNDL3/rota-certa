package br.com.rotacerta.veiculo.dominio;

import java.math.BigDecimal;
import java.util.Map;

/**
 * Dados editáveis de um veículo.
 *
 * @param prefixo  identificação do veículo na frota (ex.: V-01), única (RN02)
 * @param lugares  lugares para passageiros, sem contar o motorista (RN03)
 * @param categoriaCnh categoria mínima de CNH para dirigir o veículo: B, C, D ou E (RN11)
 * @param consumos consumo médio em km/l para cada combustível aceito (ex.: flex = gasolina + etanol)
 */
public record DadosVeiculo(
        String prefixo,
        TipoVeiculo tipo,
        String marca,
        String modelo,
        Integer ano,
        String placa,
        Integer lugares,
        CategoriaCnh categoriaCnh,
        Map<TipoCombustivel, BigDecimal> consumos) {
}
