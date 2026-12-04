package br.com.rotacerta.viagem.aplicacao;

import br.com.rotacerta.compartilhado.excecao.ConflitoDeAgendaException.Recurso;
import java.util.UUID;

/**
 * Um veículo, motorista ou passageiro ocupado num período, e o motivo.
 * Usado pela tela de viagem para avisar antes de salvar (RF07).
 *
 * @param viagemId viagem que ocupa o recurso, ou {@code null} quando o motivo é um afastamento
 */
public record Ocupacao(Recurso recurso, UUID recursoId, UUID viagemId, String motivo) {
}
