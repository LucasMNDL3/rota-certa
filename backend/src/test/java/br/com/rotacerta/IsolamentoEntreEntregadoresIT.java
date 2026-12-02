package br.com.rotacerta;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;

/** RN02: cada entregador só enxerga os próprios dados; dados de terceiros respondem 404. */
class IsolamentoEntreEntregadoresIT extends IntegracaoBase {

    @Test
    void entregadorNaoAcessaDadosDeOutro() throws Exception {
        String tokenAna = novoEntregador();
        String tokenBruno = novoEntregador();

        String veiculo = mvc.perform(comJson(post("/api/veiculos"), tokenAna, """
                        {"apelido": "Moto da Ana", "tipo": "MOTO", "consumos": {"GASOLINA": 40}}
                        """))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String veiculoId = ler(veiculo).get("id").asText();

        String jornada = mvc.perform(comJson(post("/api/jornadas"), tokenAna, """
                        {"data": "2026-12-01", "veiculoPadraoId": "%s", "combustivel": "GASOLINA", "precoLitro": 6.29}
                        """.formatted(veiculoId)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String jornadaId = ler(jornada).get("id").asText();

        // Bruno não vê nada da Ana
        mvc.perform(autenticado(get("/api/veiculos"), tokenBruno)).andExpect(jsonPath("$", hasSize(0)));
        mvc.perform(autenticado(get("/api/veiculos/" + veiculoId), tokenBruno)).andExpect(status().isNotFound());
        mvc.perform(autenticado(get("/api/jornadas/" + jornadaId), tokenBruno)).andExpect(status().isNotFound());
        mvc.perform(autenticado(get("/api/jornadas/" + jornadaId + "/corridas"), tokenBruno))
                .andExpect(status().isNotFound());
        mvc.perform(autenticado(get("/api/relatorios/jornadas/" + jornadaId), tokenBruno))
                .andExpect(status().isNotFound());

        // ...nem consegue escrever nos dados dela
        mvc.perform(comJson(post("/api/jornadas/" + jornadaId + "/corridas"), tokenBruno, "{\"distanciaKm\": 5}"))
                .andExpect(status().isNotFound());
        mvc.perform(autenticado(delete("/api/jornadas/" + jornadaId), tokenBruno)).andExpect(status().isNotFound());

        // ...nem usar o veículo dela na própria jornada
        mvc.perform(comJson(post("/api/jornadas"), tokenBruno, """
                        {"data": "2026-12-01", "veiculoPadraoId": "%s", "combustivel": "GASOLINA", "precoLitro": 6.29}
                        """.formatted(veiculoId)))
                .andExpect(status().isNotFound());

        // A mesma data pode ter jornada para entregadores diferentes
        mvc.perform(comJson(post("/api/jornadas"), tokenBruno, """
                        {"data": "2026-12-01", "combustivel": "GASOLINA", "precoLitro": 6.29}
                        """))
                .andExpect(status().isCreated());

        // A jornada da Ana continua intacta
        mvc.perform(autenticado(get("/api/jornadas/" + jornadaId), tokenAna)).andExpect(status().isOk());
    }
}
