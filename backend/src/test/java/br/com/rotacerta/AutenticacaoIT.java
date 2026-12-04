package br.com.rotacerta;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;

class AutenticacaoIT extends IntegracaoBase {

    @Autowired
    private JwtEncoder jwtEncoder;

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
    void tokenSemPapelDeAdministradorComoOsDaVersaoDeEntregadoresEhRecusado() throws Exception {
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer("rotacerta")
                .subject(UUID.randomUUID().toString())
                .issuedAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(3600))
                .build();
        String tokenAntigo = jwtEncoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(),
                claims)).getTokenValue();

        mvc.perform(autenticado(get("/api/veiculos"), tokenAntigo)).andExpect(status().isUnauthorized());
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
