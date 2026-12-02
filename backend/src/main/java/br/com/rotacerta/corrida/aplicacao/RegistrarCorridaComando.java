package br.com.rotacerta.corrida.aplicacao;

import br.com.rotacerta.corrida.dominio.DetalhesCorrida;
import br.com.rotacerta.veiculo.dominio.TipoCombustivel;
import java.math.BigDecimal;
import java.util.UUID;

/**
 * Dados para registrar (ou simular) uma corrida. Campos nulos usam os padrões da jornada.
 *
 * @param veiculoId   nulo = veículo padrão da jornada (RN05)
 * @param origem      endereço de origem; obrigatório quando a distância não é informada
 * @param destino     endereço de destino; obrigatório quando a distância não é informada
 * @param distanciaKm se informada, a API de mapas não é chamada e a corrida fica no modo MANUAL (RF08)
 * @param combustivel nulo = combustível da jornada (RN06)
 * @param precoLitro  nulo = preço do litro da jornada (RN06)
 */
public record RegistrarCorridaComando(
        UUID veiculoId,
        String origem,
        String destino,
        BigDecimal distanciaKm,
        TipoCombustivel combustivel,
        BigDecimal precoLitro,
        DetalhesCorrida detalhes) {

    boolean distanciaManual() {
        return distanciaKm != null;
    }
}
