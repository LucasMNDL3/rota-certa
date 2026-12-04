package br.com.rotacerta.viagem.dominio;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Quem vai, em qual veículo e quando. O percurso e o custo são calculados à parte.
 *
 * @param passageiroIds passageiros na ordem em que foram escolhidos; repetições são ignoradas
 * @param portaria      número do documento que autoriza a viagem (ex.: 75 ou 75/2026); opcional (RN29)
 */
public record DadosViagem(UUID veiculoId, UUID motoristaId, List<UUID> passageiroIds, Instant saida, Instant retorno,
                          String observacao, String portaria) {

    /** Sem portaria: para quem não usa numeração de documentos. */
    public DadosViagem(UUID veiculoId, UUID motoristaId, List<UUID> passageiroIds, Instant saida, Instant retorno,
                       String observacao) {
        this(veiculoId, motoristaId, passageiroIds, saida, retorno, observacao, null);
    }
}
