package br.com.rotacerta.viagem.aplicacao;

import java.time.LocalDate;
import java.util.UUID;

/**
 * Filtro da lista de viagens e da agenda. Os ids são opcionais.
 *
 * @param de  primeiro dia (inclusive)
 * @param ate último dia (inclusive)
 */
public record FiltroDeViagens(LocalDate de, LocalDate ate, UUID veiculoId, UUID motoristaId, UUID passageiroId,
                              boolean incluirCanceladas) {
}
