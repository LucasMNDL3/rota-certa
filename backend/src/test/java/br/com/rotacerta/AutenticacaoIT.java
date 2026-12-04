package br.com.rotacerta;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

class AutenticacaoIT extends IntegracaoBase {

    @Test
    void administradorDoEnvEntraEAcessaAConta() throws Exception {
        String resposta = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content("""
                        {"email": "ADMIN@teste.com", "senha": "%s"}
                        """.formatted(SENHA_ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.administrador.email").value(EMAIL_ADMIN))
                .andReturn().getResponse().getContentAsString();

        mvc.perform(autenticado(get("/api/conta"), ler(resposta).get("token").asText()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nome").value("Administrador de Teste"));
    }

    @Test
    void senhaErradaRetorna401() throws Exception {
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content("""
                        {"email": "%s", "senha": "senha-errada"}
                        """.formatted(EMAIL_ADMIN)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("E-mail ou senha incorretos."));
    }

    @Test
    void naoExisteCadastroPublico() throws Exception {
        mvc.perform(post("/api/auth/registro").contentType(MediaType.APPLICATION_JSON).content("""
                        {"nome": "Intruso", "email": "intruso@teste.com", "senha": "senha-segura-123"}
                        """))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void rotaProtegidaSemTokenOuComTokenInvalidoRetorna401() throws Exception {
        mvc.perform(get("/api/viagens?de=2030-01-01&ate=2030-01-07")).andExpect(status().isUnauthorized());
        mvc.perform(autenticado(get("/api/veiculos"), "token-invalido")).andExpect(status().isUnauthorized());
    }

    @Test
    void dadosInvalidosRetornam400ComOsCampos() throws Exception {
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content("""
                        {"email": "", "senha": ""}
                        """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erros.email").exists())
                .andExpect(jsonPath("$.erros.senha").exists());
    }

    @Test
    void documentacaoDaApiEhPublica() throws Exception {
        mvc.perform(get("/v3/api-docs")).andExpect(status().isOk());
    }
}
