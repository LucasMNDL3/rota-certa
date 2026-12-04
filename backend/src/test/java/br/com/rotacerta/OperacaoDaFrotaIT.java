package br.com.rotacerta;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Operação do dia a dia pela API: portaria, troca de veículo e motorista na lista, retorno antecipado,
 * veículo em uso ou em manutenção e veículo preferido do motorista.
 */
@DisplayName("Operação da frota")
class OperacaoDaFrotaIT extends IntegracaoBase {

    private String carro;
    private String outroCarro;
    private String joao;
    private String maria;

    @BeforeEach
    void cadastrarFrota() throws Exception {
        carro = novoCarro();
        outroCarro = novoCarro();
        joao = novoMotorista("João " + unico(), "B", "2031-12-31");
        maria = novoMotorista("Maria " + unico(), "D", "2031-12-31");
    }

    @Test
    void portariaEhUnicaESugereOProximoNumero() throws Exception {
        String sugerida = ler(mvc.perform(autenticado(get("/api/viagens/proxima-portaria"), token()))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString()).get("portaria").asText();

        mvc.perform(comJson(post("/api/viagens"), token(), comPortaria(
                        viagem(carro, joao, "[]", "2030-04-01T10:00:00Z", "2030-04-01T15:00:00Z", "80"), sugerida)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.portaria").value(sugerida));

        mvc.perform(autenticado(get("/api/viagens/proxima-portaria"), token()))
                .andExpect(jsonPath("$.portaria").value(String.valueOf(Long.parseLong(sugerida) + 1)));

        mvc.perform(comJson(post("/api/viagens"), token(), comPortaria(
                        viagem(outroCarro, maria, "[]", "2030-04-02T10:00:00Z", "2030-04-02T15:00:00Z", "80"),
                        " " + sugerida + " ")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Já existe uma viagem com a portaria " + sugerida + "."));
    }

    @Test
    void trocaVeiculoEMotoristaDireto() throws Exception {
        String id = agendar(carro, joao, "2030-04-03T10:00:00Z", "2030-04-03T15:00:00Z");

        mvc.perform(comJson(patch("/api/viagens/" + id + "/escala"), token(), """
                        {"veiculoId": "%s", "motoristaId": "%s"}
                        """.formatted(outroCarro, maria)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.veiculo.id").value(outroCarro))
                .andExpect(jsonPath("$.motorista.id").value(maria))
                .andExpect(jsonPath("$.distanciaKm").value(80.0))
                .andExpect(jsonPath("$.saida").value("2030-04-03T10:00:00Z"));
    }

    @Test
    void trocaParaVeiculoOcupadoVoltaComOChoque() throws Exception {
        String id = agendar(carro, joao, "2030-04-04T10:00:00Z", "2030-04-04T15:00:00Z");
        agendar(outroCarro, maria, "2030-04-04T12:00:00Z", "2030-04-04T18:00:00Z");

        mvc.perform(comJson(patch("/api/viagens/" + id + "/escala"), token(), """
                        {"veiculoId": "%s"}
                        """.formatted(outroCarro)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.choques", hasSize(1)))
                .andExpect(jsonPath("$.choques[0].recurso").value("VEICULO"));
    }

    @Test
    void retornoRegistradoLiberaOVeiculo() throws Exception {
        Instant agora = Instant.now().truncatedTo(ChronoUnit.SECONDS);
        String id = agendar(carro, joao, agora.minusSeconds(3600).toString(), agora.plusSeconds(4 * 3600).toString());

        mvc.perform(autenticado(post("/api/viagens/" + id + "/retorno"), token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.situacao").value("CONCLUIDA"));

        agendar(carro, maria, agora.plusSeconds(3600).toString(), agora.plusSeconds(2 * 3600).toString());
    }

    @Test
    void veiculoEmManutencaoNaoEntraEmViagemAteSerLiberado() throws Exception {
        mvc.perform(comJson(put("/api/veiculos/" + carro + "/situacao"), token(), """
                        {"motivo": "MANUTENCAO"}
                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.indisponibilidade.motivo").value("MANUTENCAO"))
                .andExpect(jsonPath("$.indisponibilidade.ate").value(nullValue()));

        mvc.perform(comJson(post("/api/viagens"), token(),
                        viagem(carro, joao, "[]", "2030-04-05T10:00:00Z", "2030-04-05T15:00:00Z", "80")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.choques[0].mensagem").value(startsWith("O veículo V-")))
                .andExpect(jsonPath("$.choques[0].recurso").value("VEICULO"));

        mvc.perform(autenticado(get("/api/viagens/disponibilidade")
                        .param("saida", "2030-04-05T10:00:00Z").param("retorno", "2030-04-05T15:00:00Z"), token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.recursoId == '%s')].motivo".formatted(carro))
                        .value(contains(startsWith("Em manutenção desde"))));

        mvc.perform(comJson(put("/api/veiculos/" + carro + "/situacao"), token(), "{}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.indisponibilidade").value(nullValue()));

        agendar(carro, joao, "2030-04-05T10:00:00Z", "2030-04-05T15:00:00Z");
    }

    @Test
    void previsaoDeLiberacaoNoPassadoEhRecusada() throws Exception {
        mvc.perform(comJson(put("/api/veiculos/" + carro + "/situacao"), token(), """
                        {"motivo": "EM_USO", "previsao": "2020-01-01T00:00:00Z"}
                        """))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.detail").value("A previsão de liberação deve ser depois de agora."));
    }

    @Test
    void veiculoPreferidoEVeiculoMaisUsadoDoMotorista() throws Exception {
        agendar(outroCarro, joao, "2030-04-06T10:00:00Z", "2030-04-06T15:00:00Z");

        mvc.perform(autenticado(get("/api/motoristas/" + joao), token()))
                .andExpect(jsonPath("$.veiculoPreferidoId").value(nullValue()))
                .andExpect(jsonPath("$.veiculoMaisUsadoId").value(outroCarro));

        mvc.perform(comJson(put("/api/motoristas/" + joao + "/veiculo-preferido"), token(), """
                        {"veiculoId": "%s"}
                        """.formatted(carro)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.veiculoPreferidoId").value(carro));

        mvc.perform(autenticado(delete("/api/veiculos/" + outroCarro), token()))
                .andExpect(status().isNoContent());
        mvc.perform(comJson(put("/api/motoristas/" + maria + "/veiculo-preferido"), token(), """
                        {"veiculoId": "%s"}
                        """.formatted(outroCarro)))
                .andExpect(status().isUnprocessableEntity());
    }

    private String agendar(String veiculo, String motorista, String saida, String retorno) throws Exception {
        String resposta = mvc.perform(comJson(post("/api/viagens"), token(),
                        viagem(veiculo, motorista, "[]", saida, retorno, "80")))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return ler(resposta).get("id").asText();
    }

    /** Acrescenta a portaria ao corpo de viagem montado por {@link #viagem}. */
    private static String comPortaria(String corpo, String portaria) {
        int fim = corpo.lastIndexOf('}');
        return corpo.substring(0, fim) + ", \"portaria\": \"" + portaria + "\"}";
    }
}
