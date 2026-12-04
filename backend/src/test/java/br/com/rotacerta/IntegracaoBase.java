package br.com.rotacerta;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.testcontainers.containers.PostgreSQLContainer;

/**
 * Base dos testes de integração: aplicação completa + PostgreSQL real em container (Testcontainers),
 * com as migrações Flyway de verdade. O container é iniciado uma vez e compartilhado por todas as classes.
 *
 * <p>Como o banco é compartilhado, cada teste cria os próprios veículos, motoristas e passageiros
 * (prefixos com sufixo aleatório), para que as viagens de um teste não choquem com as de outro.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
public abstract class IntegracaoBase {

    /** Credenciais do administrador definidas em application-test.yml. */
    protected static final String EMAIL_ADMIN = "admin@teste.com";
    protected static final String SENHA_ADMIN = "senha-dos-testes-123";

    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine");

    static {
        POSTGRES.start();
    }

    private static String tokenEmCache;

    @DynamicPropertySource
    static void configurarBanco(DynamicPropertyRegistry propriedades) {
        propriedades.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        propriedades.add("spring.datasource.username", POSTGRES::getUsername);
        propriedades.add("spring.datasource.password", POSTGRES::getPassword);
    }

    @Autowired
    protected MockMvc mvc;

    @Autowired
    protected ObjectMapper json;

    /** Token do administrador (o login é feito uma vez só). */
    protected String token() throws Exception {
        if (tokenEmCache == null) {
            String resposta = mvc.perform(post("/api/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"email": "%s", "senha": "%s"}
                                    """.formatted(EMAIL_ADMIN, SENHA_ADMIN)))
                    .andExpect(status().isOk())
                    .andReturn().getResponse().getContentAsString();
            tokenEmCache = json.readTree(resposta).get("token").asText();
        }
        return tokenEmCache;
    }

    protected static MockHttpServletRequestBuilder autenticado(MockHttpServletRequestBuilder requisicao, String token) {
        return requisicao.header(HttpHeaders.AUTHORIZATION, "Bearer " + token);
    }

    protected static MockHttpServletRequestBuilder comJson(MockHttpServletRequestBuilder requisicao, String token,
                                                           String corpo) {
        return autenticado(requisicao, token).contentType(MediaType.APPLICATION_JSON).content(corpo);
    }

    protected JsonNode ler(String conteudo) throws Exception {
        return json.readTree(conteudo);
    }

    /** Sufixo curto e único para prefixos e nomes. */
    protected static String unico() {
        return UUID.randomUUID().toString().substring(0, 6).toUpperCase();
    }

    /** Cadastra um veículo e devolve o id. */
    protected String novoVeiculo(String prefixo, String tipo, int lugares, String cnh, String consumosJson)
            throws Exception {
        String resposta = mvc.perform(comJson(post("/api/veiculos"), token(), """
                        {"prefixo": "%s", "tipo": "%s", "lugares": %d, "categoriaCnh": "%s", "consumos": %s}
                        """.formatted(prefixo, tipo, lugares, cnh, consumosJson)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return ler(resposta).get("id").asText();
    }

    /** Carro flex de 4 lugares que exige CNH B: 12,5 km/l na gasolina e 8,5 no etanol. */
    protected String novoCarro() throws Exception {
        return novoVeiculo("V-" + unico(), "CARRO", 4, "B", "{\"GASOLINA\": 12.5, \"ETANOL\": 8.5}");
    }

    protected String novoMotorista(String nome, String cnh, String validade) throws Exception {
        String resposta = mvc.perform(comJson(post("/api/motoristas"), token(), """
                        {"nome": "%s", "categoriaCnh": "%s", "validadeCnh": "%s"}
                        """.formatted(nome, cnh, validade)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return ler(resposta).get("id").asText();
    }

    protected String novoPassageiro(String nome) throws Exception {
        String resposta = mvc.perform(comJson(post("/api/passageiros"), token(), """
                        {"nome": "%s"}
                        """.formatted(nome)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return ler(resposta).get("id").asText();
    }

    /** Corpo de uma viagem com distância manual, gasolina a R$ 6,29. Horários em UTC. */
    protected static String viagem(String veiculoId, String motoristaId, String passageiroIdsJson, String saida,
                                   String retorno, String distanciaKm) {
        return """
                {"veiculoId": "%s", "motoristaId": "%s", "passageiroIds": %s,
                 "saida": "%s", "retorno": "%s", "origem": "Garagem, Goiânia, GO", "destinos": ["Anápolis, GO"],
                 "distanciaKm": %s, "combustivel": "GASOLINA", "precoLitro": 6.29}
                """.formatted(veiculoId, motoristaId, passageiroIdsJson, saida, retorno, distanciaKm);
    }
}
