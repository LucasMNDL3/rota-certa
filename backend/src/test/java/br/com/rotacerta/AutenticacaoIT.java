package br.com.rotacerta;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

class AutenticacaoIT extends IntegracaoBase {

    @Test
    void registroDevolveTokenQueDaAcessoAConta() throws Exception {
        String email = "Lucas." + UUID.randomUUID() + "@Exemplo.com";
        String resposta = mvc.perform(post("/api/auth/registro")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nome": "Lucas", "email": "%s", "senha": "senha-segura-123"}
                                """.formatted(email)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.expiraEm").isNotEmpty())
                .andExpect(jsonPath("$.entregador.email").value(email.toLowerCase()))
                .andReturn().getResponse().getContentAsString();

        String token = ler(resposta).get("token").asText();

        mvc.perform(autenticado(get("/api/conta"), token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nome").value("Lucas"))
                .andExpect(jsonPath("$.email").value(email.toLowerCase()));
    }

    @Test
    void emailDuplicadoRetorna409MesmoComMaiusculas() throws Exception {
        String email = "duplicado-" + UUID.randomUUID() + "@teste.com";
        String corpo = """
                {"nome": "A", "email": "%s", "senha": "senha-segura-123"}
                """;

        mvc.perform(post("/api/auth/registro").contentType(MediaType.APPLICATION_JSON).content(corpo.formatted(email)))
                .andExpect(status().isCreated());
        mvc.perform(post("/api/auth/registro").contentType(MediaType.APPLICATION_JSON)
                        .content(corpo.formatted(email.toUpperCase())))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Já existe uma conta com este e-mail."));
    }

    @Test
    void loginComSenhaErradaRetorna401() throws Exception {
        String email = "login-" + UUID.randomUUID() + "@teste.com";
        mvc.perform(post("/api/auth/registro").contentType(MediaType.APPLICATION_JSON).content("""
                        {"nome": "A", "email": "%s", "senha": "senha-segura-123"}
                        """.formatted(email)))
                .andExpect(status().isCreated());

        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content("""
                        {"email": "%s", "senha": "senha-segura-123"}
                        """.formatted(email)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty());

        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content("""
                        {"email": "%s", "senha": "senha-errada"}
                        """.formatted(email)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("E-mail ou senha incorretos."));
    }

    @Test
    void rotaProtegidaSemTokenOuComTokenInvalidoRetorna401() throws Exception {
        mvc.perform(get("/api/veiculos")).andExpect(status().isUnauthorized());
        mvc.perform(autenticado(get("/api/veiculos"), "token-invalido")).andExpect(status().isUnauthorized());
    }

    @Test
    void dadosInvalidosRetornam400ComOsCampos() throws Exception {
        mvc.perform(post("/api/auth/registro").contentType(MediaType.APPLICATION_JSON).content("""
                        {"nome": "", "email": "nao-e-email", "senha": "123"}
                        """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Dados inválidos"))
                .andExpect(jsonPath("$.erros.nome").exists())
                .andExpect(jsonPath("$.erros.email").exists())
                .andExpect(jsonPath("$.erros.senha").exists());
    }

    @Test
    void documentacaoDaApiEhPublica() throws Exception {
        mvc.perform(get("/v3/api-docs")).andExpect(status().isOk());
    }
}
