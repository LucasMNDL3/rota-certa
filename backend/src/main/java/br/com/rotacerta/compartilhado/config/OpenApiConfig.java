package br.com.rotacerta.compartilhado.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Documentação OpenAPI disponível em /swagger-ui.html. */
@Configuration
public class OpenApiConfig {

    private static final String ESQUEMA_JWT = "jwt";

    @Bean
    OpenAPI openApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("RotaCerta API")
                        .version("1.0.0")
                        .description("""
                                Gestão de frota: veículos, motoristas, passageiros, agenda de viagens sem choque
                                de horário e custo de cada viagem (combustível, desgaste e despesas).

                                1. Entre em `POST /api/auth/login` com o e-mail e a senha do administrador
                                   (`ADMIN_EMAIL` e `ADMIN_SENHA`).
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
