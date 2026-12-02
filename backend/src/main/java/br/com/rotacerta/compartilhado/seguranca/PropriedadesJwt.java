package br.com.rotacerta.compartilhado.seguranca;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Configuração dos tokens JWT ({@code rotacerta.jwt.*}).
 *
 * @param segredo   chave HMAC com no mínimo 32 bytes (256 bits). Vem da variável JWT_SECRET.
 * @param expiracao validade do token. Padrão de 8 horas, uma jornada de trabalho.
 * @param emissor   valor da claim {@code iss}, conferido na validação.
 */
@ConfigurationProperties(prefix = "rotacerta.jwt")
public record PropriedadesJwt(
        String segredo,
        @DefaultValue("8h") Duration expiracao,
        @DefaultValue("rotacerta") String emissor) {
}
