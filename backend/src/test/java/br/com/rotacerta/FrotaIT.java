package br.com.rotacerta;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.concurrent.ThreadLocalRandom;
import org.junit.jupiter.api.Test;

/** Cadastros da frota: veículos, motoristas, afastamentos e passageiros. */
class FrotaIT extends IntegracaoBase {

    @Test
    void cadastraCaminhaoComPrefixoEmMaiusculasEMediaDeDesgasteDoTipo() throws Exception {
        String prefixo = "cm-" + unico().toLowerCase();

        mvc.perform(comJson(post("/api/veiculos"), token(), """
                        {"prefixo": "%s", "tipo": "CAMINHAO", "modelo": "Accelo 1016", "lugares": 2,
                         "categoriaCnh": "C", "consumos": {"DIESEL": 6}}
                        """.formatted(prefixo)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.prefixo").value(prefixo.toUpperCase()))
                .andExpect(jsonPath("$.lugares").value(2))
                .andExpect(jsonPath("$.categoriaCnh").value("C"))
                .andExpect(jsonPath("$.custoDesgastePorKm").value(1.0));
    }

    @Test
    void prefixoRepetidoRetorna409MesmoComMinusculas() throws Exception {
        String prefixo = "G-" + unico();
        novoVeiculo(prefixo, "GUINCHO", 1, "C", "{\"DIESEL\": 5}");

        mvc.perform(comJson(post("/api/veiculos"), token(), """
                        {"prefixo": "%s", "tipo": "GUINCHO", "lugares": 1, "categoriaCnh": "C", "consumos": {"DIESEL": 5}}
                        """.formatted(prefixo.toLowerCase())))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Já existe um veículo com o prefixo " + prefixo + "."));
    }

    @Test
    void vanComMaisDe8LugaresExigeCnhD() throws Exception {
        mvc.perform(comJson(post("/api/veiculos"), token(), """
                        {"prefixo": "VAN-%s", "tipo": "VAN", "lugares": 15, "categoriaCnh": "B", "consumos": {"DIESEL": 9}}
                        """.formatted(unico())))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.detail").value("Veículo com mais de 8 lugares para passageiros exige CNH D ou E."));
    }

    @Test
    void motoristaDesativadoSaiDaListaPadrao() throws Exception {
        String nome = "Motorista " + unico();
        String id = novoMotorista(nome, "D", "2031-05-10");

        mvc.perform(autenticado(delete("/api/motoristas/" + id), token())).andExpect(status().isNoContent());

        mvc.perform(autenticado(get("/api/motoristas"), token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id == '%s')]".formatted(id)).isEmpty());
        mvc.perform(autenticado(get("/api/motoristas?incluirInativos=true"), token()))
                .andExpect(jsonPath("$[?(@.id == '%s')].ativo".formatted(id)).value(false));
    }

    @Test
    void afastamentosDoMotoristaNaoSeSobrepoem() throws Exception {
        String id = novoMotorista("Motorista " + unico(), "B", "2031-05-10");
        String afastamentos = "/api/motoristas/" + id + "/afastamentos";

        mvc.perform(comJson(post(afastamentos), token(), """
                        {"tipo": "FERIAS", "inicio": "2030-07-01", "fim": "2030-07-15"}
                        """))
                .andExpect(status().isCreated());
        mvc.perform(comJson(post(afastamentos), token(), """
                        {"tipo": "FOLGA", "inicio": "2030-07-15", "fim": "2030-07-15"}
                        """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value(containsString("férias de 01/07 a 15/07")));
        mvc.perform(comJson(post(afastamentos), token(), """
                        {"tipo": "OUTRO", "inicio": "2030-07-20", "fim": "2030-07-20"}
                        """))
                .andExpect(status().isUnprocessableEntity());

        mvc.perform(autenticado(get("/api/afastamentos?de=2030-07-10&ate=2030-07-12"), token()))
                .andExpect(jsonPath("$[?(@.motoristaId == '%s')].tipo".formatted(id)).value("FERIAS"));
    }

    @Test
    void documentoDePassageiroEhUnicoIgnorandoPontuacao() throws Exception {
        String documento = "%011d".formatted(ThreadLocalRandom.current().nextLong(100_000_000_000L));
        mvc.perform(comJson(post("/api/passageiros"), token(), """
                        {"nome": "Ana", "documento": "%s"}
                        """.formatted(documento)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.documento").value(documento));

        String comPontuacao = documento.substring(0, 3) + "." + documento.substring(3, 6) + "."
                + documento.substring(6, 9) + "-" + documento.substring(9);
        mvc.perform(comJson(post("/api/passageiros"), token(), """
                        {"nome": "Outra Ana", "documento": "%s"}
                        """.formatted(comPontuacao)))
                .andExpect(status().isConflict());
    }

    @Test
    void editaVeiculoMantendoOProprioPrefixo() throws Exception {
        String prefixo = "V-" + unico();
        String id = novoVeiculo(prefixo, "CAMINHONETE", 4, "B", "{\"DIESEL\": 10}");

        mvc.perform(comJson(put("/api/veiculos/" + id), token(), """
                        {"prefixo": "%s", "tipo": "CAMINHONETE", "modelo": "Hilux", "lugares": 4, "categoriaCnh": "B",
                         "consumos": {"DIESEL": 10.5}}
                        """.formatted(prefixo)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.modelo").value("Hilux"))
                .andExpect(jsonPath("$.custoDesgastePorKm").value(0.55));
    }
}
