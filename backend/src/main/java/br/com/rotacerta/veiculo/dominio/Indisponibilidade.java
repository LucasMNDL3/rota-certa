package br.com.rotacerta.veiculo.dominio;

import br.com.rotacerta.compartilhado.dominio.Periodo;
import br.com.rotacerta.compartilhado.dominio.RegraDeNegocioException;
import br.com.rotacerta.compartilhado.dominio.Validar;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

/**
 * Veículo fora da escala por um motivo que a agenda não conhece: em uso sem viagem marcada ou em manutenção
 * (RN30). Vale de {@code desde} até a previsão de liberação; sem previsão, até o administrador liberar.
 *
 * @param ate previsão de liberação, exclusiva; {@code null} quando não há previsão
 */
public record Indisponibilidade(MotivoIndisponibilidade motivo, Instant desde, Instant ate) {

    private static final DateTimeFormatter DIA_E_HORA = DateTimeFormatter.ofPattern("dd/MM 'às' HH:mm");

    public Indisponibilidade {
        Validar.obrigatorio(motivo, "motivo");
        Validar.obrigatorio(desde, "início");
        if (ate != null && !ate.isAfter(desde)) {
            throw new RegraDeNegocioException("A previsão de liberação deve ser depois do início.");
        }
    }

    /** {@code true} se o veículo está indisponível em algum instante do período. */
    public boolean cruzaCom(Periodo periodo) {
        return periodo.fim().isAfter(desde) && (ate == null || ate.isAfter(periodo.inicio()));
    }

    /** {@code false} depois da previsão de liberação: aí o veículo volta sozinho para a escala. */
    public boolean vigenteEm(Instant instante) {
        return ate == null || instante.isBefore(ate);
    }

    /** Texto para mensagens: "em manutenção desde 04/12 às 14:30, com previsão até 06/12 às 18:00". */
    public String descrever(ZoneId fuso) {
        String texto = "%s desde %s".formatted(motivo.descricao(), DIA_E_HORA.withZone(fuso).format(desde));
        return ate == null ? texto : texto + ", com previsão até " + DIA_E_HORA.withZone(fuso).format(ate);
    }
}
