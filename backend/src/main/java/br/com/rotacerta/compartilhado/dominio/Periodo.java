package br.com.rotacerta.compartilhado.dominio;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Intervalo de tempo semiaberto {@code [inicio, fim)}: inclui o início e exclui o fim.
 *
 * <p>Com o fim exclusivo, uma viagem que volta às 12:00 não choca com outra que sai às 12:00
 * (RN23). É a mesma semântica do {@code tstzrange(..., '[)')} usado nas restrições do banco.
 */
public record Periodo(Instant inicio, Instant fim) {

    private static final DateTimeFormatter DIA = DateTimeFormatter.ofPattern("dd/MM");
    private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("HH:mm");

    public Periodo {
        Validar.obrigatorio(inicio, "início");
        Validar.obrigatorio(fim, "fim");
        if (!fim.isAfter(inicio)) {
            throw new RegraDeNegocioException("O fim do período deve ser depois do início.");
        }
    }

    /** Dias inteiros, do início do primeiro dia ao fim do último, no fuso informado. */
    public static Periodo dosDias(LocalDate primeiroDia, LocalDate ultimoDia, ZoneId fuso) {
        Validar.obrigatorio(primeiroDia, "primeiro dia");
        Validar.obrigatorio(ultimoDia, "último dia");
        return new Periodo(primeiroDia.atStartOfDay(fuso).toInstant(),
                ultimoDia.plusDays(1).atStartOfDay(fuso).toInstant());
    }

    /** Dois períodos se cruzam quando um começa antes do outro terminar, nos dois sentidos. */
    public boolean cruzaCom(Periodo outro) {
        return inicio.isBefore(outro.fim) && outro.inicio.isBefore(fim);
    }

    public boolean contem(Instant instante) {
        return !instante.isBefore(inicio) && instante.isBefore(fim);
    }

    public Duration duracao() {
        return Duration.between(inicio, fim);
    }

    /** Dia do último instante do período (o fim é exclusivo). */
    public LocalDate ultimoDia(ZoneId fuso) {
        return fim.minusNanos(1).atZone(fuso).toLocalDate();
    }

    /**
     * Texto curto para mensagens: "10/12 das 08:00 às 18:00" no mesmo dia,
     * ou "de 10/12 08:00 a 12/12 18:00" quando passa de um dia.
     */
    public String descrever(ZoneId fuso) {
        ZonedDateTime de = inicio.atZone(fuso);
        ZonedDateTime ate = fim.atZone(fuso);
        if (de.toLocalDate().equals(ate.toLocalDate())) {
            return "%s das %s às %s".formatted(DIA.format(de), HORA.format(de), HORA.format(ate));
        }
        return "de %s %s a %s %s".formatted(DIA.format(de), HORA.format(de), DIA.format(ate), HORA.format(ate));
    }
}
