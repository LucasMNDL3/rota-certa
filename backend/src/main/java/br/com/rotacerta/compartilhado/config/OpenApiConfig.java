package br.com.rotacerta.compartilhado.config;

import br.com.rotacerta.compartilhado.seguranca.IdEntregador;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springdoc.core.utils.SpringDocUtils;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Documentação OpenAPI disponível em /swagger-ui.html. */
@Configuration
public class OpenApiConfig {

    private static final String ESQUEMA_JWT = "jwt";

    static {
        // O id do entregador vem do token, não da requisição: não deve aparecer como parâmetro no Swagger.
        SpringDocUtils.getConfig().addAnnotationsToIgnore(IdEntregador.class);
    }

    @Bean
    OpenAPI openApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("RotaCerta API")
                        .version("0.1.0")
                        .description("""
                                Controle de corridas, combustível e despesas para entregadores.

                                1. Crie uma conta em `POST /api/auth/registro` ou entre em `POST /api/auth/login`.
                                2. Clique em **Authorize** e cole o `token` recebido.
                                """)
                        .license(new License().name("MIT")))
                .components(new Components().addSecuritySchemes(ESQUEMA_JWT, new SecurityScheme()
                        .type(SecurityScheme.Type.HTTP)
                        .scheme("bearer")
                        .bearerFormat("JWT")))
                .addSecurityItem(new SecurityRequirement().addList(ESQUEMA_JWT));
    }
}
