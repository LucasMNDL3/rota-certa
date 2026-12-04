package br.com.rotacerta.viagem.dominio;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Quem vai, em qual veículo e quando. O percurso e o custo são calculados à parte.
 *
 * @param passageiroIds passageiros na ordem em que foram escolhidos; repetições são ignoradas
 */
public record DadosViagem(UUID veiculoId, UUID motoristaId, List<UUID> passageiroIds, Instant saida, Instant retorno,
                          String observacao) {
}
