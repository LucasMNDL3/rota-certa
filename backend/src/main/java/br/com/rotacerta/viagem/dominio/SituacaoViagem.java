package br.com.rotacerta.viagem.dominio;

/** Situação da viagem, calculada a partir do horário atual (só o cancelamento é gravado). */
public enum SituacaoViagem {
    AGENDADA,
    EM_ANDAMENTO,
    CONCLUIDA,
    CANCELADA
}
