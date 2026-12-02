package br.com.rotacerta.compartilhado.config;

import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Relógio injetável. Serviços pedem a hora ao {@link Clock} em vez de chamar
 * {@code Instant.now()}, o que permite controlar o tempo nos testes.
 */
@Configuration
public class RelogioConfig {

    @Bean
    Clock relogio() {
        return Clock.systemUTC();
    }
}
