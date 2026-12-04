package br.com.rotacerta.viagem.aplicacao;

import br.com.rotacerta.veiculo.dominio.TipoCombustivel;
import br.com.rotacerta.viagem.dominio.DadosViagem;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Pedido para agendar, alterar ou simular uma viagem.
 *
 * @param destinos       cidades ou locais, na ordem da visita
 * @param retornaAOrigem a distância inclui a volta ao local de saída
 * @param distanciaKm    preenchida só quando a distância é informada à mão (RF10); senão o mapa calcula
 * @param precoLitro     preço do litro do combustível escolhido, pago nesta viagem
 */
public record ViagemComando(
        UUID veiculoId,
        UUID motoristaId,
        List<UUID> passageiroIds,
        Instant saida,
        Instant retorno,
        String origem,
        List<String> destinos,
        boolean retornaAOrigem,
        BigDecimal distanciaKm,
        TipoCombustivel combustivel,
        BigDecimal precoLitro,
        String observacao) {

    DadosViagem dados() {
        return new DadosViagem(veiculoId, motoristaId, passageiroIds, saida, retorno, observacao);
    }

    /** Local de saída seguido dos destinos, sem espaços nas pontas. */
    List<String> enderecos() {
        List<String> enderecos = new ArrayList<>();
        enderecos.add(origem == null ? null : origem.strip());
        if (destinos != null) {
            destinos.forEach(destino -> enderecos.add(destino == null ? null : destino.strip()));
        }
        return enderecos;
    }
}
