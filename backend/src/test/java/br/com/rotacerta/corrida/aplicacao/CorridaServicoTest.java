package br.com.rotacerta.corrida.aplicacao;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import br.com.rotacerta.compartilhado.dominio.RegraDeNegocioException;
import br.com.rotacerta.corrida.aplicacao.porta.CorridaRepositorio;
import br.com.rotacerta.corrida.dominio.Corrida;
import br.com.rotacerta.corrida.dominio.DetalhesCorrida;
import br.com.rotacerta.corrida.dominio.ModoDistancia;
import br.com.rotacerta.jornada.aplicacao.JornadaServico;
import br.com.rotacerta.jornada.dominio.DadosJornada;
import br.com.rotacerta.jornada.dominio.Jornada;
import br.com.rotacerta.mapa.aplicacao.ServicoDeRotas;
import br.com.rotacerta.mapa.dominio.Coordenada;
import br.com.rotacerta.mapa.dominio.LocalEncontrado;
import br.com.rotacerta.mapa.dominio.PerfilDeRota;
import br.com.rotacerta.mapa.dominio.Trajeto;
import br.com.rotacerta.veiculo.aplicacao.VeiculoServico;
import br.com.rotacerta.veiculo.dominio.DadosVeiculo;
import br.com.rotacerta.veiculo.dominio.TabelaDeDesgaste;
import br.com.rotacerta.veiculo.dominio.TipoCombustivel;
import br.com.rotacerta.veiculo.dominio.TipoVeiculo;
import br.com.rotacerta.veiculo.dominio.Veiculo;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class CorridaServicoTest {

    private static final UUID ENTREGADOR = UUID.randomUUID();
    private static final Instant AGORA = Instant.parse("2026-12-02T15:00:00Z");

    @Mock
    private CorridaRepositorio repositorio;
    @Mock
    private JornadaServico jornadaServico;
    @Mock
    private VeiculoServico veiculoServico;
    @Mock
    private ServicoDeRotas servicoDeRotas;

    private CorridaServico servico;

    @BeforeEach
    void configurar() {
        servico = new CorridaServico(repositorio, jornadaServico, veiculoServico, servicoDeRotas,
                new TabelaDeDesgaste(new BigDecimal("0.20"), new BigDecimal("0.30")), Clock.fixed(AGORA, ZoneOffset.UTC));
    }

    private static Veiculo motoFlex() {
        return Veiculo.cadastrar(ENTREGADOR, new DadosVeiculo("Titan", TipoVeiculo.MOTO, null, null, null, null,
                Map.of(TipoCombustivel.GASOLINA, new BigDecimal("38"), TipoCombustivel.ETANOL, new BigDecimal("27"))),
                AGORA);
    }

    private static Jornada jornada(UUID veiculoPadraoId) {
        return Jornada.abrir(ENTREGADOR, new DadosJornada(LocalDate.of(2026, 12, 2), veiculoPadraoId,
                TipoCombustivel.GASOLINA, new BigDecimal("6.29"), null), AGORA);
    }

    private static RegistrarCorridaComando manual(String km) {
        return new RegistrarCorridaComando(null, null, null, new BigDecimal(km), null, null, DetalhesCorrida.VAZIO);
    }

    @Test
    void usaVeiculoPadraoDaJornadaESemDistanciaNaoChamaAApiDeMapas() {
        Veiculo moto = motoFlex();
        Jornada jornada = jornada(moto.id());
        when(jornadaServico.buscar(ENTREGADOR, jornada.id())).thenReturn(jornada);
        when(veiculoServico.buscar(ENTREGADOR, moto.id())).thenReturn(moto);

        Corrida simulada = servico.simular(ENTREGADOR, jornada.id(), manual("7.4"));

        assertThat(simulada.veiculoId()).isEqualTo(moto.id());
        assertThat(simulada.percurso().modo()).isEqualTo(ModoDistancia.MANUAL);
        assertThat(simulada.custo().valor()).isEqualByComparingTo("1.22");
        // Média de desgaste da moto: 7,4 × 0,20 = R$ 1,48
        assertThat(simulada.parametros().custoDesgastePorKm()).isEqualByComparingTo("0.20");
        assertThat(simulada.custoDesgaste()).isEqualByComparingTo("1.48");
        assertThat(simulada.custoTotal()).isEqualByComparingTo("2.70");
        verifyNoInteractions(servicoDeRotas, repositorio);
    }

    @Test
    void calculaADistanciaPelaApiQuandoRecebeOrigemEDestino() {
        Veiculo moto = motoFlex();
        Jornada jornada = jornada(moto.id());
        when(jornadaServico.buscar(ENTREGADOR, jornada.id())).thenReturn(jornada);
        when(veiculoServico.buscar(ENTREGADOR, moto.id())).thenReturn(moto);
        when(servicoDeRotas.calcular("Praça Cívica", "Setor Bueno", PerfilDeRota.MOTO)).thenReturn(new Trajeto(
                new LocalEncontrado("Praça Cívica, Goiânia", new Coordenada(-16.68, -49.25)),
                new LocalEncontrado("Setor Bueno, Goiânia", new Coordenada(-16.70, -49.27)),
                new BigDecimal("7.40"), 14));
        when(repositorio.salvar(any())).thenAnswer(chamada -> chamada.getArgument(0));

        Corrida corrida = servico.registrar(ENTREGADOR, jornada.id(), new RegistrarCorridaComando(
                null, "Praça Cívica", "Setor Bueno", null, null, null, DetalhesCorrida.VAZIO));

        assertThat(corrida.percurso().modo()).isEqualTo(ModoDistancia.ROTA_CALCULADA);
        assertThat(corrida.percurso().origem().endereco()).isEqualTo("Praça Cívica, Goiânia");
        assertThat(corrida.percurso().duracaoMinutos()).isEqualTo(14);
        assertThat(corrida.custo().valor()).isEqualByComparingTo("1.22");
    }

    @Test
    void combustivelEPrecoDaCorridaSobrepoemOsDaJornada() {
        Veiculo moto = motoFlex();
        Jornada jornada = jornada(moto.id());
        when(jornadaServico.buscar(ENTREGADOR, jornada.id())).thenReturn(jornada);
        when(veiculoServico.buscar(ENTREGADOR, moto.id())).thenReturn(moto);

        Corrida corrida = servico.simular(ENTREGADOR, jornada.id(), new RegistrarCorridaComando(
                null, null, null, new BigDecimal("27"), TipoCombustivel.ETANOL, new BigDecimal("4.59"),
                DetalhesCorrida.VAZIO));

        // 27 km ÷ 27 km/l = 1 L de etanol a R$ 4,59
        assertThat(corrida.parametros().combustivel()).isEqualTo(TipoCombustivel.ETANOL);
        assertThat(corrida.custo().litros()).isEqualByComparingTo("1.000");
        assertThat(corrida.custo().valor()).isEqualByComparingTo("4.59");
    }

    @Test
    void combustivelDiferenteDoDaJornadaExigePrecoNaCorrida() {
        Veiculo moto = motoFlex();
        Jornada jornada = jornada(moto.id());
        when(jornadaServico.buscar(ENTREGADOR, jornada.id())).thenReturn(jornada);
        when(veiculoServico.buscar(ENTREGADOR, moto.id())).thenReturn(moto);

        assertThatThrownBy(() -> servico.simular(ENTREGADOR, jornada.id(), new RegistrarCorridaComando(
                null, null, null, new BigDecimal("10"), TipoCombustivel.ETANOL, null, DetalhesCorrida.VAZIO)))
                .isInstanceOf(RegraDeNegocioException.class)
                .hasMessage("Informe o preço do litro de etanol: a jornada está com gasolina.");
    }

    @Test
    void mesmoCombustivelDaJornadaUsaOPrecoDaJornada() {
        Veiculo moto = motoFlex();
        Jornada jornada = jornada(moto.id());
        when(jornadaServico.buscar(ENTREGADOR, jornada.id())).thenReturn(jornada);
        when(veiculoServico.buscar(ENTREGADOR, moto.id())).thenReturn(moto);

        Corrida corrida = servico.simular(ENTREGADOR, jornada.id(), new RegistrarCorridaComando(
                null, null, null, new BigDecimal("10"), TipoCombustivel.GASOLINA, null, DetalhesCorrida.VAZIO));

        assertThat(corrida.parametros().precoLitro()).isEqualByComparingTo("6.29");
    }

    @Test
    void semVeiculoNaCorridaNemNaJornadaFalha() {
        Jornada jornada = jornada(null);
        when(jornadaServico.buscar(ENTREGADOR, jornada.id())).thenReturn(jornada);

        assertThatThrownBy(() -> servico.simular(ENTREGADOR, jornada.id(), manual("5")))
                .isInstanceOf(RegraDeNegocioException.class)
                .hasMessageContaining("veículo padrão");
    }

    @Test
    void semDistanciaExigeOrigemEDestino() {
        Veiculo moto = motoFlex();
        Jornada jornada = jornada(moto.id());
        when(jornadaServico.buscar(ENTREGADOR, jornada.id())).thenReturn(jornada);
        when(veiculoServico.buscar(ENTREGADOR, moto.id())).thenReturn(moto);

        assertThatThrownBy(() -> servico.simular(ENTREGADOR, jornada.id(), new RegistrarCorridaComando(
                null, "Praça Cívica", " ", null, null, null, DetalhesCorrida.VAZIO)))
                .isInstanceOf(RegraDeNegocioException.class)
                .hasMessageContaining("origem e destino");
        verifyNoInteractions(servicoDeRotas);
    }

    @Test
    void veiculoDesativadoNaoRecebeCorridas() {
        Veiculo moto = motoFlex();
        moto.desativar();
        Jornada jornada = jornada(moto.id());
        when(jornadaServico.buscar(ENTREGADOR, jornada.id())).thenReturn(jornada);
        when(veiculoServico.buscar(ENTREGADOR, moto.id())).thenReturn(moto);

        assertThatThrownBy(() -> servico.registrar(ENTREGADOR, jornada.id(), manual("5")))
                .isInstanceOf(RegraDeNegocioException.class)
                .hasMessageContaining("desativado");
    }
}
