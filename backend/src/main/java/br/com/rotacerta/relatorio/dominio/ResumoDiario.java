package br.com.rotacerta.relatorio.dominio;

import java.time.LocalDate;
import java.util.UUID;

/** Resultado de um dia trabalhado dentro de um período. */
public record ResumoDiario(LocalDate data, UUID jornadaId, ResumoFinanceiro resumo) {
}
