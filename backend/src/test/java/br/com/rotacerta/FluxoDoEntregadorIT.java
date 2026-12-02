package br.com.rotacerta;

import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.greaterThan;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;

/**
 * O dia de trabalho completo de um entregador, de ponta a ponta pela API:
 * veículo → jornada → corridas (manual e calculada) → despesa → resumo → período.
 * Usa o provedor de mapas simulado (application-test.yml).
 */
class FluxoDoEntregadorIT extends IntegracaoBase {

    private static final String MOTO = """
            {"apelido": "Titan 160", "tipo": "MOTO", "marca": "Honda", "placa": "abc-1d23",
             "consumos": {"GASOLINA": 38}}
            """;

    @Test
    void diaDeTrabalhoCompleto() throws Exception {
        String token = novoEntregador();

        // 1. Veículo
        String veiculo = mvc.perform(comJson(post("/api/veiculos"), token, MOTO))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.placa").value("ABC1D23"))
                .andExpect(jsonPath("$.consumos.GASOLINA").value(38.0))
                .andExpect(jsonPath("$.custoDesgastePorKm").value(0.20))
                .andReturn().getResponse().getContentAsString();
        String veiculoId = ler(veiculo).get("id").asText();

        // 2. Jornada com veículo padrão, gasolina a R$ 6,29
        String jornada = mvc.perform(comJson(post("/api/jornadas"), token, """
                        {"data": "2026-12-01", "veiculoPadraoId": "%s", "combustivel": "GASOLINA", "precoLitro": 6.29}
                        """.formatted(veiculoId)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String jornadaId = ler(jornada).get("id").asText();
        String corridas = "/api/jornadas/" + jornadaId + "/corridas";

        // 3. Simulação não salva nada
        mvc.perform(comJson(post(corridas + "/simulacao"), token, """
                        {"distanciaKm": 7.4, "valorRecebido": 12.00}
                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(nullValue()))
                .andExpect(jsonPath("$.custoCombustivel").value(1.22));
        mvc.perform(autenticado(get(corridas), token)).andExpect(jsonPath("$", hasSize(0)));

        // 4. Corrida com distância manual: exemplo da documentação (RN07 e RN17)
        String corridaManual = mvc.perform(comJson(post(corridas), token, """
                        {"distanciaKm": 7.4, "valorRecebido": 12.00, "plataforma": "iFood"}
                        """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.modoDistancia").value("MANUAL"))
                .andExpect(jsonPath("$.litros").value(0.195))
                .andExpect(jsonPath("$.custoCombustivel").value(1.22))
                .andExpect(jsonPath("$.custoDesgaste").value(1.48))
                .andExpect(jsonPath("$.custoTotal").value(2.70))
                .andExpect(jsonPath("$.saldo").value(9.30))
                .andReturn().getResponse().getContentAsString();
        String corridaManualId = ler(corridaManual).get("id").asText();

        // 5. Corrida com distância calculada pelo provedor de mapas
        mvc.perform(comJson(post(corridas), token, """
                        {"origem": "Praça Cívica, Goiânia", "destino": "Setor Bueno, Goiânia", "valorRecebido": 9.50}
                        """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.modoDistancia").value("ROTA_CALCULADA"))
                .andExpect(jsonPath("$.distanciaKm").value(greaterThan(0.0)))
                .andExpect(jsonPath("$.origem.endereco").value(endsWith("(simulado)")))
                .andExpect(jsonPath("$.origem.latitude").isNumber());

        // 6. Despesa
        mvc.perform(comJson(post("/api/jornadas/" + jornadaId + "/despesas"), token, """
                        {"categoria": "ALIMENTACAO", "descricao": "Almoço", "valor": 25}
                        """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.valor").value(25.0));

        // 7. Resumo da jornada
        mvc.perform(autenticado(get("/api/relatorios/jornadas/" + jornadaId), token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.resumo.quantidadeCorridas").value(2))
                .andExpect(jsonPath("$.resumo.despesas").value(25.0))
                .andExpect(jsonPath("$.resumo.despesasPorCategoria.ALIMENTACAO").value(25.0))
                .andExpect(jsonPath("$.resumo.ganhos").value(21.5));

        // 8. Editar o valor recebido muda o saldo, mas não o custo
        mvc.perform(comJson(patch(corridas + "/" + corridaManualId), token, """
                        {"valorRecebido": 15.00, "plataforma": "iFood", "observacao": "gorjeta"}
                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.custoCombustivel").value(1.22))
                .andExpect(jsonPath("$.saldo").value(12.30));

        // 9. Snapshot (RN08): mudar o consumo do veículo não altera corridas já registradas
        mvc.perform(comJson(put("/api/veiculos/" + veiculoId), token, MOTO.replace("38", "45")))
                .andExpect(status().isOk());
        mvc.perform(autenticado(get(corridas), token))
                .andExpect(jsonPath("$[0].id").value(corridaManualId))
                .andExpect(jsonPath("$[0].consumoKmPorLitro").value(38.0))
                .andExpect(jsonPath("$[0].custoCombustivel").value(1.22));

        // 10. Uma jornada por data (RN03)
        mvc.perform(comJson(post("/api/jornadas"), token, """
                        {"data": "2026-12-01", "combustivel": "GASOLINA", "precoLitro": 6.29}
                        """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Já existe uma jornada em 01/12/2026."));

        // 11. Resumo do período
        mvc.perform(autenticado(get("/api/relatorios/periodo?de=2026-11-01&ate=2026-12-31"), token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.diasTrabalhados").value(1))
                .andExpect(jsonPath("$.dias", hasSize(1)))
                .andExpect(jsonPath("$.dias[0].data").value("2026-12-01"))
                .andExpect(jsonPath("$.total.quantidadeCorridas").value(2));

        // 12. Veículo desativado não recebe corridas (RN09)
        mvc.perform(autenticado(delete("/api/veiculos/" + veiculoId), token)).andExpect(status().isNoContent());
        mvc.perform(comJson(post(corridas), token, "{\"distanciaKm\": 3}"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.detail").value(endsWith("está desativado.")));

        // 13. Excluir a jornada remove corridas e despesas junto (RF15)
        mvc.perform(autenticado(delete("/api/jornadas/" + jornadaId), token)).andExpect(status().isNoContent());
        mvc.perform(autenticado(get("/api/jornadas/" + jornadaId), token)).andExpect(status().isNotFound());
        mvc.perform(autenticado(get("/api/relatorios/periodo?de=2026-11-01&ate=2026-12-31"), token))
                .andExpect(jsonPath("$.diasTrabalhados").value(0))
                .andExpect(jsonPath("$.total.quantidadeCorridas").value(0));
    }

    @Test
    void mediaDeDesgasteDependeDoTipoDoVeiculoEEntraNoResumo() throws Exception {
        String token = novoEntregador();

        String carro = mvc.perform(comJson(post("/api/veiculos"), token, """
                        {"apelido": "Onix", "tipo": "CARRO", "consumos": {"GASOLINA": 12.5}}
                        """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.custoDesgastePorKm").value(0.30))
                .andReturn().getResponse().getContentAsString();
        String carroId = ler(carro).get("id").asText();

        String jornada = mvc.perform(comJson(post("/api/jornadas"), token, """
                        {"data": "2026-12-03", "veiculoPadraoId": "%s", "combustivel": "GASOLINA", "precoLitro": 6.25}
                        """.formatted(carroId)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String jornadaId = ler(jornada).get("id").asText();

        // 10 km de carro: combustível 10 × 6,25 ÷ 12,5 = R$ 5,00 + desgaste 10 × 0,30 = R$ 3,00 (RN17)
        mvc.perform(comJson(post("/api/jornadas/" + jornadaId + "/corridas"), token, """
                        {"distanciaKm": 10, "valorRecebido": 20.00}
                        """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.custoCombustivel").value(5.0))
                .andExpect(jsonPath("$.custoDesgasteKm").value(0.30))
                .andExpect(jsonPath("$.custoDesgaste").value(3.0))
                .andExpect(jsonPath("$.custoTotal").value(8.0))
                .andExpect(jsonPath("$.saldo").value(12.0));

        mvc.perform(autenticado(get("/api/relatorios/jornadas/" + jornadaId), token))
                .andExpect(jsonPath("$.resumo.custoDesgaste").value(3.0))
                .andExpect(jsonPath("$.resumo.custoTotal").value(8.0))
                .andExpect(jsonPath("$.resumo.lucroLiquido").value(12.0))
                .andExpect(jsonPath("$.resumo.custoPorKm").value(0.80));
    }

    @Test
    void corridaComEtanolNumaJornadaDeGasolinaUsaOConsumoEOPrecoDoEtanol() throws Exception {
        String token = novoEntregador();
        String carro = mvc.perform(comJson(post("/api/veiculos"), token, """
                        {"apelido": "Onix flex", "tipo": "CARRO", "consumos": {"GASOLINA": 12.5, "ETANOL": 8.5}}
                        """))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String jornada = mvc.perform(comJson(post("/api/jornadas"), token, """
                        {"data": "2026-12-04", "veiculoPadraoId": "%s", "combustivel": "GASOLINA", "precoLitro": 6.29}
                        """.formatted(ler(carro).get("id").asText())))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String corridas = "/api/jornadas/" + ler(jornada).get("id").asText() + "/corridas";

        // Sem preço do etanol, a corrida é recusada (RN18)
        mvc.perform(comJson(post(corridas), token, "{\"distanciaKm\": 17, \"combustivel\": \"ETANOL\"}"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.detail").value("Informe o preço do litro de etanol: a jornada está com gasolina."));

        // 17 km ÷ 8,5 km/l = 2 L de etanol a R$ 4,49 = R$ 8,98
        mvc.perform(comJson(post(corridas), token, """
                        {"distanciaKm": 17, "combustivel": "ETANOL", "precoLitro": 4.49}
                        """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.combustivel").value("ETANOL"))
                .andExpect(jsonPath("$.consumoKmPorLitro").value(8.5))
                .andExpect(jsonPath("$.precoLitro").value(4.49))
                .andExpect(jsonPath("$.litros").value(2.0))
                .andExpect(jsonPath("$.custoCombustivel").value(8.98));
    }

    @Test
    void veiculoPrecisaAceitarOCombustivelDaJornada() throws Exception {
        String token = novoEntregador();
        String veiculo = mvc.perform(comJson(post("/api/veiculos"), token, MOTO))
                .andReturn().getResponse().getContentAsString();

        mvc.perform(comJson(post("/api/jornadas"), token, """
                        {"data": "2026-12-02", "veiculoPadraoId": "%s", "combustivel": "ETANOL", "precoLitro": 4.59}
                        """.formatted(ler(veiculo).get("id").asText())))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.detail").value("O veículo \"Titan 160\" não tem consumo cadastrado para etanol."));
    }

    @Test
    void periodoMaiorQueUmAnoEhRejeitado() throws Exception {
        String token = novoEntregador();

        mvc.perform(autenticado(get("/api/relatorios/periodo?de=2025-01-01&ate=2026-12-31"), token))
                .andExpect(status().isUnprocessableEntity());
    }
}
