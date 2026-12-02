package br.com.rotacerta.compartilhado.seguranca;

import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Origens autorizadas a chamar a API pelo navegador ({@code rotacerta.cors.origens}).
 * Em produção o frontend é servido na mesma origem (proxy do Nginx) e o CORS nem entra em ação.
 */
@ConfigurationProperties(prefix = "rotacerta.cors")
public record PropriedadesCors(@DefaultValue("http://localhost:5173") List<String> origens) {
}
