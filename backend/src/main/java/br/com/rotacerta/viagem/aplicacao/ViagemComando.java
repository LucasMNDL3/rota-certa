package br.com.rotacerta.viagem.aplicacao;

import br.com.rotacerta.veiculo.dominio.TipoCombustivel;
import br.com.rotacerta.viagem.dominio.DadosViagem;
import br.com.rotacerta.viagem.dominio.Local;
import br.com.rotacerta.viagem.dominio.ModoDistancia;
import br.com.rotacerta.viagem.dominio.Percurso;
import br.com.rotacerta.viagem.dominio.Viagem;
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
 * @param portaria       número do documento que autoriza a viagem; opcional (RN29)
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
        String observacao,
        String portaria) {

    /** Sem portaria. */
    public ViagemComando(UUID veiculoId, UUID motoristaId, List<UUID> passageiroIds, Instant saida, Instant retorno,
                         String origem, List<String> destinos, boolean retornaAOrigem, BigDecimal distanciaKm,
                         TipoCombustivel combustivel, BigDecimal precoLitro, String observacao) {
        this(veiculoId, motoristaId, passageiroIds, saida, retorno, origem, destinos, retornaAOrigem, distanciaKm,
                combustivel, precoLitro, observacao, null);
    }

    /**
     * A mesma viagem com outro veículo e/ou outro motorista: troca feita direto na lista de portarias (RF17).
     * Mantém locais, horários, combustível e preço. A distância informada à mão continua a mesma;
     * a calculada pelo mapa é reaproveitada se o veículo não mudar (RN09).
     */
    static ViagemComando trocandoEscala(Viagem viagem, UUID veiculoId, UUID motoristaId) {
        Percurso percurso = viagem.percurso();
        return new ViagemComando(
                veiculoId == null ? viagem.veiculoId() : veiculoId,
                motoristaId == null ? viagem.motoristaId() : motoristaId,
                viagem.passageiroIds(), viagem.saida(), viagem.retorno(),
                percurso.origem().endereco(),
                percurso.destinos().stream().map(Local::endereco).toList(),
                percurso.retornaAOrigem(),
                percurso.modo() == ModoDistancia.MANUAL ? percurso.distanciaKm() : null,
                viagem.parametros().combustivel(), viagem.parametros().precoLitro(),
                viagem.observacao(), viagem.portaria());
    }

    DadosViagem dados() {
        return new DadosViagem(veiculoId, motoristaId, passageiroIds, saida, retorno, observacao, portaria);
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
