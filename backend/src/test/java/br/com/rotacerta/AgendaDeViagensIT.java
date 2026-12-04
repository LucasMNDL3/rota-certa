package br.com.rotacerta;

import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Agenda de viagens pela API: custo, choque de horário de veículo, motorista e passageiro,
 * afastamento, CNH, lotação, cancelamento e disponibilidade.
 *
 * <p>Horários em UTC; em Brasília é 3 horas a menos (13:00Z = 10:00).
 */
@DisplayName("Agenda de viagens")
class AgendaDeViagensIT extends IntegracaoBase {

    private String carro;
    private String outroCarro;
    private String joao;
    private String maria;
    private String ana;

    @BeforeEach
    void cadastrarFrota() throws Exception {
        carro = novoCarro();
        outroCarro = novoCarro();
        joao = novoMotorista("João " + unico(), "B", "2031-12-31");
        maria = novoMotorista("Maria " + unico(), "D", "2031-12-31");
        ana = novoPassageiro("Ana " + unico());
    }

    @Test
    void agendaCalculaCustosEAPaginaDaViagemSomaAsDespesas() throws Exception {
        String resposta = mvc.perform(comJson(post("/api/viagens"), token(),
                        viagem(carro, joao, "[\"%s\"]".formatted(ana), "2030-03-10T10:00:00Z", "2030-03-10T15:00:00Z",
                                "120")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.situacao").value("AGENDADA"))
                .andExpect(jsonPath("$.veiculo.id").value(carro))
                .andExpect(jsonPath("$.passageiros", hasSize(1)))
                // 120 km ÷ 12,5 km/l × R$ 6,29 = R$ 60,38; desgaste de carro 120 × R$ 0,30 = R$ 36,00
                .andExpect(jsonPath("$.custos.combustivel").value(60.38))
                .andExpect(jsonPath("$.custos.desgaste").value(36.0))
                .andExpect(jsonPath("$.custos.total").value(96.38))
                .andReturn().getResponse().getContentAsString();
        String id = ler(resposta).get("id").asText();

        mvc.perform(comJson(post("/api/viagens/" + id + "/despesas"), token(), """
                        {"categoria": "ALIMENTACAO", "valor": 45}
                        """))
                .andExpect(status().isCreated());

        mvc.perform(autenticado(get("/api/viagens/" + id), token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.despesas", hasSize(1)))
                .andExpect(jsonPath("$.custos.despesas").value(45.0))
                .andExpect(jsonPath("$.custos.total").value(141.38))
                .andExpect(jsonPath("$.custos.custoPorPassageiro").value(141.38));
    }

    @Test
    void semDistanciaOMapaCalculaARotaPelosDestinos() throws Exception {
        mvc.perform(comJson(post("/api/viagens"), token(), """
                        {"veiculoId": "%s", "motoristaId": "%s", "saida": "2030-03-11T10:00:00Z",
                         "retorno": "2030-03-11T20:00:00Z", "origem": "Garagem, Goiânia",
                         "destinos": ["Anápolis, GO", "Pirenópolis, GO"], "combustivel": "ETANOL", "precoLitro": 4.49}
                        """.formatted(carro, joao)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.modoDistancia").value("ROTA_CALCULADA"))
                .andExpect(jsonPath("$.destinos", hasSize(2)))
                .andExpect(jsonPath("$.destinos[1].endereco").value(endsWith("(simulado)")))
                .andExpect(jsonPath("$.consumoKmPorLitro").value(8.5));
    }

    @Test
    void carroJaEmUsoNoHorarioRetorna409ComAvisoDoChoque() throws Exception {
        agendar(carro, joao, "[]", "2030-03-12T10:00:00Z", "2030-03-12T15:00:00Z");

        mvc.perform(comJson(post("/api/viagens"), token(),
                        viagem(carro, maria, "[]", "2030-03-12T14:00:00Z", "2030-03-12T18:00:00Z", "40")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.title").value("Choque de horário"))
                .andExpect(jsonPath("$.choques", hasSize(1)))
                .andExpect(jsonPath("$.choques[0].recurso").value("VEICULO"))
                .andExpect(jsonPath("$.detail").value(endsWith("já está em uso 12/03 das 07:00 às 12:00 (viagem para Anápolis).")));
    }

    @Test
    void motoristaNaoPodeTerDuasViagensQueSeCruzamMesmoEmOutroCarro() throws Exception {
        agendar(carro, joao, "[]", "2030-03-13T10:00:00Z", "2030-03-13T15:00:00Z");

        mvc.perform(comJson(post("/api/viagens"), token(),
                        viagem(outroCarro, joao, "[]", "2030-03-13T12:00:00Z", "2030-03-13T13:00:00Z", "40")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.choques[0].recurso").value("MOTORISTA"))
                .andExpect(jsonPath("$.choques[0].recursoId").value(joao));
    }

    @Test
    void passageiroNaoPodeEstarEmDuasViagensAoMesmoTempo() throws Exception {
        agendar(carro, joao, "[\"%s\"]".formatted(ana), "2030-03-14T10:00:00Z", "2030-03-14T15:00:00Z");

        mvc.perform(comJson(post("/api/viagens"), token(),
                        viagem(outroCarro, maria, "[\"%s\"]".formatted(ana), "2030-03-14T11:00:00Z",
                                "2030-03-14T12:00:00Z", "40")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.choques[0].recurso").value("PASSAGEIRO"))
                .andExpect(jsonPath("$.choques[0].recursoId").value(ana));
    }

    @Test
    void voltarAoMeioDiaESairAoMeioDiaNaoEhChoque() throws Exception {
        agendar(carro, joao, "[]", "2030-03-15T10:00:00Z", "2030-03-15T15:00:00Z");

        mvc.perform(comJson(post("/api/viagens"), token(),
                        viagem(carro, joao, "[]", "2030-03-15T15:00:00Z", "2030-03-15T18:00:00Z", "40")))
                .andExpect(status().isCreated());
    }

    @Test
    void viagemCanceladaLiberaOHorario() throws Exception {
        String id = agendar(carro, joao, "[]", "2030-03-16T10:00:00Z", "2030-03-16T15:00:00Z");

        mvc.perform(comJson(post("/api/viagens/" + id + "/cancelamento"), token(), """
                        {"motivo": "Evento adiado"}
                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.situacao").value("CANCELADA"));

        mvc.perform(comJson(post("/api/viagens"), token(),
                        viagem(carro, joao, "[]", "2030-03-16T10:00:00Z", "2030-03-16T15:00:00Z", "40")))
                .andExpect(status().isCreated());
        mvc.perform(comJson(put("/api/viagens/" + id), token(),
                        viagem(carro, joao, "[]", "2030-03-16T10:00:00Z", "2030-03-16T15:00:00Z", "40")))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void motoristaAfastadoNaoEntraNaEscalaEViagemMarcadaImpedeOAfastamento() throws Exception {
        mvc.perform(comJson(post("/api/motoristas/" + joao + "/afastamentos"), token(), """
                        {"tipo": "ATESTADO", "inicio": "2030-03-17", "fim": "2030-03-18"}
                        """))
                .andExpect(status().isCreated());

        mvc.perform(comJson(post("/api/viagens"), token(),
                        viagem(carro, joao, "[]", "2030-03-18T10:00:00Z", "2030-03-18T15:00:00Z", "40")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value(endsWith("está afastado nesse período (atestado de 17/03 a 18/03).")));

        agendar(carro, maria, "[]", "2030-03-20T10:00:00Z", "2030-03-20T15:00:00Z");
        mvc.perform(comJson(post("/api/motoristas/" + maria + "/afastamentos"), token(), """
                        {"tipo": "FERIAS", "inicio": "2030-03-19", "fim": "2030-03-30"}
                        """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.choques[0].viagemId").isNotEmpty());
    }

    @Test
    void cnhPrecisaCobrirACategoriaDoVeiculo() throws Exception {
        String caminhao = novoVeiculo("CM-" + unico(), "CAMINHAO", 2, "C", "{\"DIESEL\": 5}");

        mvc.perform(comJson(post("/api/viagens"), token(), """
                        {"veiculoId": "%s", "motoristaId": "%s", "saida": "2030-03-21T10:00:00Z",
                         "retorno": "2030-03-21T15:00:00Z", "origem": "Garagem", "destinos": ["Anápolis"],
                         "distanciaKm": 100, "combustivel": "DIESEL", "precoLitro": 6.1}
                        """.formatted(caminhao, joao)))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.detail").value(endsWith("exige categoria C.")));
    }

    @Test
    void naoLevaMaisPassageirosQueOsLugaresDoVeiculo() throws Exception {
        String guincho = novoVeiculo("G-" + unico(), "GUINCHO", 1, "C", "{\"DIESEL\": 5}");
        String bruno = novoPassageiro("Bruno " + unico());

        mvc.perform(comJson(post("/api/viagens"), token(), """
                        {"veiculoId": "%s", "motoristaId": "%s", "passageiroIds": ["%s", "%s"],
                         "saida": "2030-03-22T10:00:00Z", "retorno": "2030-03-22T15:00:00Z", "origem": "Garagem",
                         "destinos": ["Anápolis"], "distanciaKm": 100, "combustivel": "DIESEL", "precoLitro": 6.1}
                        """.formatted(guincho, maria, ana, bruno)))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.detail").value(endsWith("tem 1 lugar para passageiros e a viagem tem 2.")));
    }

    @Test
    void disponibilidadeAvisaQuemEstaOcupadoAntesDeSalvar() throws Exception {
        String id = agendar(carro, joao, "[\"%s\"]".formatted(ana), "2030-03-23T10:00:00Z", "2030-03-23T15:00:00Z");

        mvc.perform(autenticado(get("/api/viagens/disponibilidade")
                        .param("saida", "2030-03-23T12:00:00Z").param("retorno", "2030-03-23T13:00:00Z"), token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.recursoId == '%s')].recurso".formatted(carro)).value("VEICULO"))
                .andExpect(jsonPath("$[?(@.recursoId == '%s')].motivo".formatted(ana))
                        .value("Em viagem para Anápolis, 23/03 das 07:00 às 12:00"));

        // Editando a própria viagem, ela não conta
        mvc.perform(autenticado(get("/api/viagens/disponibilidade")
                        .param("saida", "2030-03-23T12:00:00Z").param("retorno", "2030-03-23T13:00:00Z")
                        .param("ignorar", id), token()))
                .andExpect(jsonPath("$[?(@.viagemId == '%s')]".formatted(id)).isEmpty());
    }

    @Test
    void agendaListaPorPeriodoEFiltraPorMotorista() throws Exception {
        String daMaria = agendar(outroCarro, maria, "[]", "2030-03-24T10:00:00Z", "2030-03-24T15:00:00Z");
        agendar(carro, joao, "[]", "2030-03-24T10:00:00Z", "2030-03-24T15:00:00Z");

        mvc.perform(autenticado(get("/api/viagens?de=2030-03-24&ate=2030-03-24&motoristaId=" + maria), token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(daMaria));
    }

    @Test
    void relatorioSomaOsCustosDasViagensQueSairamNoPeriodo() throws Exception {
        agendar(carro, joao, "[]", "2030-04-02T10:00:00Z", "2030-04-02T15:00:00Z");

        mvc.perform(autenticado(get("/api/relatorios/periodo?de=2030-04-02&ate=2030-04-02"), token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.porVeiculo[?(@.veiculoId == '%s')].resumo.viagens".formatted(carro)).value(1))
                .andExpect(jsonPath("$.porMotorista[?(@.motoristaId == '%s')].resumo.km".formatted(joao)).value(40.0));
    }

    private String agendar(String veiculo, String motorista, String passageiros, String saida, String retorno)
            throws Exception {
        String resposta = mvc.perform(comJson(post("/api/viagens"), token(),
                        viagem(veiculo, motorista, passageiros, saida, retorno, "40")))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return ler(resposta).get("id").asText();
    }
}
