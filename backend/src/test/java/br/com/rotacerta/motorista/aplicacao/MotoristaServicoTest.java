package br.com.rotacerta.motorista.aplicacao;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import br.com.rotacerta.compartilhado.dominio.RegraDeNegocioException;
import br.com.rotacerta.motorista.aplicacao.porta.MotoristaRepositorio;
import br.com.rotacerta.motorista.aplicacao.porta.ViagensDoMotorista;
import br.com.rotacerta.motorista.aplicacao.porta.ViagensDoMotorista.UsoDeVeiculo;
import br.com.rotacerta.motorista.dominio.DadosMotorista;
import br.com.rotacerta.motorista.dominio.Motorista;
import br.com.rotacerta.veiculo.aplicacao.VeiculoServico;
import br.com.rotacerta.veiculo.dominio.CategoriaCnh;
import br.com.rotacerta.veiculo.dominio.DadosVeiculo;
import br.com.rotacerta.veiculo.dominio.TipoCombustivel;
import br.com.rotacerta.veiculo.dominio.TipoVeiculo;
import br.com.rotacerta.veiculo.dominio.Veiculo;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("Motoristas: veículo preferido e veículo mais usado")
class MotoristaServicoTest {

    private static final Instant AGORA = Instant.parse("2026-12-04T15:00:00Z");
    private static final Instant NOVENTA_DIAS_ATRAS = Instant.parse("2026-09-05T15:00:00Z");

    @Mock
    private MotoristaRepositorio repositorio;
    @Mock
    private VeiculoServico veiculoServico;
    @Mock
    private ViagensDoMotorista viagensDoMotorista;

    private MotoristaServico servico;
    private final Motorista joao = Motorista.cadastrar(
            new DadosMotorista("João Silva", null, CategoriaCnh.B, LocalDate.of(2030, 1, 1)), AGORA);
    private final UUID maria = UUID.randomUUID();
    private final Veiculo v1 = carro("V-01");
    private final Veiculo v2 = carro("V-02");

    @BeforeEach
    void configurar() {
        servico = new MotoristaServico(repositorio, veiculoServico, viagensDoMotorista,
                Clock.fixed(AGORA, ZoneOffset.UTC));
        when(repositorio.buscar(joao.id())).thenReturn(Optional.of(joao));
        when(repositorio.salvar(any())).thenAnswer(chamada -> chamada.getArgument(0));
        when(veiculoServico.listar(false)).thenReturn(List.of(v1, v2));
        when(veiculoServico.buscar(v1.id())).thenReturn(v1);
    }

    @Test
    void maisUsadoEhOVeiculoComMaisViagensNosUltimos90Dias() {
        when(viagensDoMotorista.usoDeVeiculosDesde(NOVENTA_DIAS_ATRAS)).thenReturn(List.of(
                new UsoDeVeiculo(joao.id(), v1.id(), 3, AGORA.minusSeconds(86_400)),
                new UsoDeVeiculo(joao.id(), v2.id(), 5, AGORA.minusSeconds(864_000))));

        assertThat(servico.veiculosMaisUsados()).containsExactly(Map.entry(joao.id(), v2.id()));
    }

    @Test
    void noEmpateGanhaOVeiculoDaViagemMaisRecente() {
        when(viagensDoMotorista.usoDeVeiculosDesde(any())).thenReturn(List.of(
                new UsoDeVeiculo(maria, v1.id(), 2, AGORA.minusSeconds(86_400)),
                new UsoDeVeiculo(maria, v2.id(), 2, AGORA.minusSeconds(3_600))));

        assertThat(servico.veiculosMaisUsados()).containsEntry(maria, v2.id());
    }

    @Test
    void veiculoDesativadoNaoContaComoMaisUsado() {
        UUID desativado = UUID.randomUUID();
        when(viagensDoMotorista.usoDeVeiculosDesde(any())).thenReturn(List.of(
                new UsoDeVeiculo(joao.id(), desativado, 9, AGORA),
                new UsoDeVeiculo(joao.id(), v1.id(), 1, AGORA)));

        assertThat(servico.veiculosMaisUsados()).containsEntry(joao.id(), v1.id());
    }

    @Test
    void defineETiraOVeiculoPreferido() {
        assertThat(servico.definirVeiculoPreferido(joao.id(), v1.id()).veiculoPreferidoId()).contains(v1.id());
        assertThat(servico.definirVeiculoPreferido(joao.id(), null).veiculoPreferidoId()).isEmpty();
    }

    @Test
    void veiculoPreferidoPrecisaEstarAtivo() {
        Veiculo desativado = carro("V-09");
        desativado.desativar();
        when(veiculoServico.buscar(desativado.id())).thenReturn(desativado);

        assertThatThrownBy(() -> servico.definirVeiculoPreferido(joao.id(), desativado.id()))
                .isInstanceOf(RegraDeNegocioException.class)
                .hasMessage("O veículo V-09 está desativado.");
        verify(repositorio, never()).salvar(any());
    }

    private static Veiculo carro(String prefixo) {
        return Veiculo.cadastrar(new DadosVeiculo(prefixo, TipoVeiculo.CARRO, null, null, null, null, 4,
                CategoriaCnh.B, Map.of(TipoCombustivel.GASOLINA, new BigDecimal("12.5"))), AGORA);
    }
}
