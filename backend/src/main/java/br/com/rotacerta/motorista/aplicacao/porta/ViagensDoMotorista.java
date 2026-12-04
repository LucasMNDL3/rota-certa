package br.com.rotacerta.motorista.aplicacao.porta;

import br.com.rotacerta.compartilhado.dominio.Periodo;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Porta de saída para consultar as viagens de um motorista sem depender do módulo de viagens.
 * Implementada pelo módulo de viagens (inversão de dependência): é ele que conhece motoristas, não o contrário.
 */
public interface ViagensDoMotorista {

    /** Viagens não canceladas do motorista que cruzam o período, em ordem de saída. */
    List<ViagemMarcada> marcadasNoPeriodo(UUID motoristaId, Periodo periodo);

    /** Quantas viagens não canceladas cada motorista fez em cada veículo, saindo a partir do instante. */
    List<UsoDeVeiculo> usoDeVeiculosDesde(Instant desde);

    /** @param ultimaSaida saída da viagem mais recente do motorista nesse veículo, para desempatar */
    record UsoDeVeiculo(UUID motoristaId, UUID veiculoId, long viagens, Instant ultimaSaida) {
    }

    /**
     * Resumo de uma viagem, suficiente para explicar um choque de horário.
     *
     * @param destinos destinos separados por vírgula
     */
    record ViagemMarcada(UUID id, String prefixoVeiculo, String destinos, Instant saida, Instant retorno) {

        public Periodo periodo() {
            return new Periodo(saida, retorno);
        }
    }
}
