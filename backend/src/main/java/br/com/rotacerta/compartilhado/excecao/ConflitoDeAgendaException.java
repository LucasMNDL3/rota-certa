package br.com.rotacerta.compartilhado.excecao;

import java.util.List;
import java.util.UUID;

/**
 * Choque de horário na agenda: veículo, motorista ou passageiro já ocupado no período (RN20 a RN22).
 * A API responde 409 com a lista completa de choques, para a tela mostrar todos de uma vez.
 */
public class ConflitoDeAgendaException extends ConflitoException {

    private final transient List<Choque> choques;

    public ConflitoDeAgendaException(List<Choque> choques) {
        super(choques.isEmpty() ? "A agenda tem um choque de horário." : choques.get(0).mensagem());
        this.choques = List.copyOf(choques);
    }

    public List<Choque> choques() {
        return choques;
    }

    /** O que está ocupado. */
    public enum Recurso {
        VEICULO,
        MOTORISTA,
        PASSAGEIRO
    }

    /**
     * Um choque de horário.
     *
     * @param recursoId id do veículo, motorista ou passageiro ocupado
     * @param viagemId  viagem que ocupa o horário, ou {@code null} quando o motivo é um afastamento
     * @param mensagem  explicação pronta para mostrar ao administrador
     */
    public record Choque(Recurso recurso, UUID recursoId, UUID viagemId, String mensagem) {
    }
}
