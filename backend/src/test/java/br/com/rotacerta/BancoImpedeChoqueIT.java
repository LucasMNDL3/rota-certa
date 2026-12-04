package br.com.rotacerta;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * A última barreira contra o choque de horário fica no banco (ADR 0011): mesmo gravando direto,
 * sem passar pela aplicação, duas viagens válidas do mesmo veículo no mesmo horário são recusadas.
 * É o que protege a agenda quando duas pessoas salvam ao mesmo tempo.
 */
@DisplayName("Restrições de exclusão do banco")
class BancoImpedeChoqueIT extends IntegracaoBase {

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void bancoRecusaMesmoVeiculoEmDuasViagensQueSeCruzam() throws Exception {
        UUID carro = UUID.fromString(novoCarro());
        UUID joao = UUID.fromString(novoMotorista("João " + unico(), "B", "2031-12-31"));
        UUID maria = UUID.fromString(novoMotorista("Maria " + unico(), "B", "2031-12-31"));

        inserir(carro, joao, "2030-05-10T10:00:00Z", "2030-05-10T15:00:00Z", false);

        assertThatThrownBy(() -> inserir(carro, maria, "2030-05-10T14:00:00Z", "2030-05-10T16:00:00Z", false))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("ex_viagem_veiculo_sem_choque");
    }

    @Test
    void bancoRecusaMesmoMotoristaMasAceitaViagemCanceladaEHorarioEncostado() throws Exception {
        UUID carro = UUID.fromString(novoCarro());
        UUID outroCarro = UUID.fromString(novoCarro());
        UUID joao = UUID.fromString(novoMotorista("João " + unico(), "B", "2031-12-31"));

        inserir(carro, joao, "2030-05-11T10:00:00Z", "2030-05-11T15:00:00Z", false);
        inserir(outroCarro, joao, "2030-05-11T15:00:00Z", "2030-05-11T18:00:00Z", false);
        inserir(outroCarro, joao, "2030-05-11T11:00:00Z", "2030-05-11T12:00:00Z", true);

        assertThatThrownBy(() -> inserir(outroCarro, joao, "2030-05-11T11:00:00Z", "2030-05-11T12:00:00Z", false))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    private void inserir(UUID veiculo, UUID motorista, String saida, String retorno, boolean cancelada) {
        jdbc.update("""
                insert into viagem (id, veiculo_id, motorista_id, saida, retorno, origem_endereco, retorna_a_origem,
                                    distancia_km, modo_distancia, combustivel, preco_litro, consumo_km_por_litro,
                                    custo_desgaste_km, litros, custo_combustivel, custo_desgaste, cancelada, criada_em)
                values (?, ?, ?, ?, ?, 'Garagem', true, 10, 'MANUAL', 'GASOLINA', 6, 10, 0.3, 1, 6, 3, ?, now())
                """, UUID.randomUUID(), veiculo, motorista, Timestamp.from(Instant.parse(saida)),
                Timestamp.from(Instant.parse(retorno)), cancelada);
    }
}
