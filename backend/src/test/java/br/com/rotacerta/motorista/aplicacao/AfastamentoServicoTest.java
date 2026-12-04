package br.com.rotacerta.motorista.aplicacao;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import br.com.rotacerta.compartilhado.dominio.RegraDeNegocioException;
import br.com.rotacerta.compartilhado.excecao.ConflitoDeAgendaException;
import br.com.rotacerta.compartilhado.excecao.ConflitoException;
import br.com.rotacerta.motorista.aplicacao.porta.AfastamentoRepositorio;
import br.com.rotacerta.motorista.aplicacao.porta.ViagensDoMotorista;
import br.com.rotacerta.motorista.aplicacao.porta.ViagensDoMotorista.ViagemMarcada;
import br.com.rotacerta.motorista.dominio.Afastamento;
import br.com.rotacerta.motorista.dominio.DadosAfastamento;
import br.com.rotacerta.motorista.dominio.DadosMotorista;
import br.com.rotacerta.motorista.dominio.Motorista;
import br.com.rotacerta.motorista.dominio.TipoAfastamento;
import br.com.rotacerta.veiculo.dominio.CategoriaCnh;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AfastamentoServicoTest {

    private static final Instant AGORA = Instant.parse("2026-12-04T15:00:00Z");

    @Mock
    private AfastamentoRepositorio repositorio;
    @Mock
    private MotoristaServico motoristaServico;
    @Mock
    private ViagensDoMotorista viagensDoMotorista;

    private AfastamentoServico servico;
    private final Motorista joao = Motorista.cadastrar(
            new DadosMotorista("João Silva", null, CategoriaCnh.B, LocalDate.of(2030, 1, 1)), AGORA);

    @BeforeEach
    void configurar() {
        servico = new AfastamentoServico(repositorio, motoristaServico, viagensDoMotorista,
                Clock.fixed(AGORA, ZoneOffset.UTC), ZoneId.of("America/Sao_Paulo"));
        when(motoristaServico.buscar(joao.id())).thenReturn(joao);
        when(repositorio.listarDoMotoristaQueCruzam(any(), any(), any())).thenReturn(List.of());
        when(viagensDoMotorista.marcadasNoPeriodo(any(), any())).thenReturn(List.of());
        when(repositorio.salvar(any())).thenAnswer(chamada -> chamada.getArgument(0));
    }

    @Test
    void registraQuandoAAgendaDoMotoristaEstaLivre() {
        Afastamento atestado = servico.registrar(joao.id(), dados(TipoAfastamento.ATESTADO, "2026-12-10", "2026-12-12"));

        assertThat(atestado.motoristaId()).isEqualTo(joao.id());
        verify(repositorio).salvar(atestado);
    }

    @Test
    void recusaQuandoOMotoristaJaEstaEscaladoEmViagem() {
        when(viagensDoMotorista.marcadasNoPeriodo(any(), any())).thenReturn(List.of(new ViagemMarcada(
                UUID.randomUUID(), "V-01", "Anápolis",
                Instant.parse("2026-12-11T10:00:00Z"), Instant.parse("2026-12-11T15:00:00Z"))));

        assertThatThrownBy(() -> servico.registrar(joao.id(), dados(TipoAfastamento.FERIAS, "2026-12-10", "2026-12-20")))
                .isInstanceOf(ConflitoDeAgendaException.class)
                .hasMessage("João Silva tem viagem marcada 11/12 das 07:00 às 12:00 (V-01 para Anápolis). "
                        + "Troque o motorista dessa viagem antes de registrar o afastamento.");
        verify(repositorio, never()).salvar(any());
    }

    @Test
    void recusaDoisAfastamentosNoMesmoDia() {
        Afastamento ferias = Afastamento.registrar(joao.id(), dados(TipoAfastamento.FERIAS, "2026-12-20", "2026-12-30"),
                AGORA);
        when(repositorio.listarDoMotoristaQueCruzam(any(), any(), any())).thenReturn(List.of(ferias));

        assertThatThrownBy(() -> servico.registrar(joao.id(), dados(TipoAfastamento.FOLGA, "2026-12-30", "2026-12-30")))
                .isInstanceOf(ConflitoException.class)
                .hasMessage("João Silva já tem férias de 20/12 a 30/12 nesse período.");
    }

    @Test
    void naEdicaoOProprioAfastamentoNaoConta() {
        Afastamento ferias = Afastamento.registrar(joao.id(), dados(TipoAfastamento.FERIAS, "2026-12-20", "2026-12-30"),
                AGORA);
        when(repositorio.buscar(ferias.id())).thenReturn(Optional.of(ferias));
        when(repositorio.listarDoMotoristaQueCruzam(any(), any(), any())).thenReturn(List.of(ferias));

        Afastamento alterado = servico.atualizar(joao.id(), ferias.id(),
                dados(TipoAfastamento.FERIAS, "2026-12-21", "2026-12-31"));

        assertThat(alterado.fim()).isEqualTo(LocalDate.of(2026, 12, 31));
    }

    @Test
    void consultaDaAgendaTemNoMaximoUmAno() {
        assertThatThrownBy(() -> servico.listarNoPeriodo(LocalDate.of(2026, 1, 1), LocalDate.of(2027, 1, 2)))
                .isInstanceOf(RegraDeNegocioException.class);
    }

    private static DadosAfastamento dados(TipoAfastamento tipo, String inicio, String fim) {
        return new DadosAfastamento(tipo, LocalDate.parse(inicio), LocalDate.parse(fim), null);
    }
}
