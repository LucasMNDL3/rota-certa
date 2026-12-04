package br.com.rotacerta.compartilhado.config;

import java.time.Clock;
import java.time.ZoneId;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Relógio e fuso horário injetáveis.
 *
 * <p>Serviços pedem a hora ao {@link Clock} em vez de chamar {@code Instant.now()}, o que permite
 * controlar o tempo nos testes. Os horários são gravados em UTC; o fuso só define o que é "um dia"
 * (afastamentos, filtros por data) e como as horas aparecem nas mensagens.
 */
@Configuration
public class RelogioConfig {

    @Bean
    Clock relogio() {
        return Clock.systemUTC();
    }

    @Bean
    ZoneId fusoHorario(@Value("${rotacerta.fuso-horario:America/Sao_Paulo}") String fuso) {
        return ZoneId.of(fuso);
    }
}
