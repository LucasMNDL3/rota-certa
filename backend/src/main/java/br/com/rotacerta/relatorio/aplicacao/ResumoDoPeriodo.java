package br.com.rotacerta.relatorio.aplicacao;

import br.com.rotacerta.relatorio.dominio.ResumoDeCustos;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Resultado do relatório de um período.
 *
 * @param porVeiculo   do veículo que mais custou para o que menos custou
 * @param porMotorista do motorista com mais viagens para o com menos
 * @param porDia       em ordem cronológica, só os dias com viagem
 */
public record ResumoDoPeriodo(LocalDate de, LocalDate ate, ResumoDeCustos total, List<PorVeiculo> porVeiculo,
                              List<PorMotorista> porMotorista, List<PorDia> porDia) {

    public record PorVeiculo(UUID veiculoId, ResumoDeCustos resumo) {
    }

    public record PorMotorista(UUID motoristaId, ResumoDeCustos resumo) {
    }

    public record PorDia(LocalDate data, ResumoDeCustos resumo) {
    }
}
