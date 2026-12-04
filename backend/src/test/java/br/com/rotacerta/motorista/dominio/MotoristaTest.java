package br.com.rotacerta.motorista.dominio;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import br.com.rotacerta.compartilhado.dominio.RegraDeNegocioException;
import br.com.rotacerta.veiculo.dominio.CategoriaCnh;
import java.time.Instant;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class MotoristaTest {

    private static final Instant AGORA = Instant.parse("2026-12-04T15:00:00Z");

    private static Motorista motorista(CategoriaCnh categoria, LocalDate validade) {
        return Motorista.cadastrar(new DadosMotorista(" João Silva ", "(62) 99999-0000", categoria, validade), AGORA);
    }

    @Test
    void cadastraAtivo() {
        Motorista motorista = motorista(CategoriaCnh.D, LocalDate.of(2030, 1, 1));

        assertThat(motorista.nome()).isEqualTo("João Silva");
        assertThat(motorista.ativo()).isTrue();
    }

    @Test
    void cnhPrecisaCobrirACategoriaDoVeiculo() {
        Motorista motorista = motorista(CategoriaCnh.B, LocalDate.of(2030, 1, 1));

        motorista.garantirHabilitadoPara(CategoriaCnh.B, "V-01", LocalDate.of(2026, 12, 10));
        assertThatThrownBy(() -> motorista.garantirHabilitadoPara(CategoriaCnh.C, "CM-01", LocalDate.of(2026, 12, 10)))
                .isInstanceOf(RegraDeNegocioException.class)
                .hasMessage("João Silva tem CNH categoria B e o veículo CM-01 exige categoria C.");
    }

    @Test
    void cnhPrecisaValerAteOUltimoDiaDaViagem() {
        Motorista motorista = motorista(CategoriaCnh.B, LocalDate.of(2026, 12, 11));

        motorista.garantirHabilitadoPara(CategoriaCnh.B, "V-01", LocalDate.of(2026, 12, 11));
        assertThatThrownBy(() -> motorista.garantirHabilitadoPara(CategoriaCnh.B, "V-01", LocalDate.of(2026, 12, 12)))
                .isInstanceOf(RegraDeNegocioException.class)
                .hasMessage("A CNH de João Silva vence em 11/12/2026, antes do fim da viagem.");
    }

    @Test
    void desativadoNaoEntraNaEscala() {
        Motorista motorista = motorista(CategoriaCnh.B, LocalDate.of(2030, 1, 1));
        motorista.desativar();

        assertThatThrownBy(motorista::garantirAtivo).isInstanceOf(RegraDeNegocioException.class);
    }

    @Test
    void categoriaEValidadeSaoObrigatorias() {
        assertThatThrownBy(() -> motorista(null, LocalDate.of(2030, 1, 1))).isInstanceOf(RegraDeNegocioException.class);
        assertThatThrownBy(() -> motorista(CategoriaCnh.B, null)).isInstanceOf(RegraDeNegocioException.class);
    }
}
