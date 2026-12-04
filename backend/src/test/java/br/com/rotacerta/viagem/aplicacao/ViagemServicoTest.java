package br.com.rotacerta.viagem.aplicacao;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import br.com.rotacerta.compartilhado.dominio.RegraDeNegocioException;
import br.com.rotacerta.compartilhado.excecao.ConflitoDeAgendaException;
import br.com.rotacerta.compartilhado.excecao.ConflitoDeAgendaException.Choque;
import br.com.rotacerta.compartilhado.excecao.ConflitoDeAgendaException.Recurso;
import br.com.rotacerta.compartilhado.excecao.ConflitoException;
import br.com.rotacerta.mapa.aplicacao.ServicoDeRotas;
import br.com.rotacerta.mapa.dominio.Coordenada;
import br.com.rotacerta.mapa.dominio.LocalEncontrado;
import br.com.rotacerta.mapa.dominio.PerfilDeRota;
import br.com.rotacerta.mapa.dominio.Trajeto;
import br.com.rotacerta.motorista.aplicacao.AfastamentoServico;
import br.com.rotacerta.motorista.aplicacao.MotoristaServico;
import br.com.rotacerta.motorista.dominio.Afastamento;
import br.com.rotacerta.motorista.dominio.DadosAfastamento;
import br.com.rotacerta.motorista.dominio.DadosMotorista;
import br.com.rotacerta.motorista.dominio.Motorista;
import br.com.rotacerta.motorista.dominio.TipoAfastamento;
import br.com.rotacerta.passageiro.aplicacao.PassageiroServico;
import br.com.rotacerta.passageiro.dominio.DadosPassageiro;
import br.com.rotacerta.passageiro.dominio.Passageiro;
import br.com.rotacerta.veiculo.aplicacao.VeiculoServico;
import br.com.rotacerta.veiculo.dominio.CategoriaCnh;
import br.com.rotacerta.veiculo.dominio.DadosVeiculo;
import br.com.rotacerta.veiculo.dominio.MotivoIndisponibilidade;
import br.com.rotacerta.veiculo.dominio.TabelaDeDesgaste;
import br.com.rotacerta.veiculo.dominio.TipoCombustivel;
import br.com.rotacerta.veiculo.dominio.TipoVeiculo;
import br.com.rotacerta.veiculo.dominio.Veiculo;
import br.com.rotacerta.viagem.aplicacao.porta.ViagemRepositorio;
import br.com.rotacerta.viagem.dominio.DadosViagem;
import br.com.rotacerta.viagem.dominio.Local;
import br.com.rotacerta.viagem.dominio.ModoDistancia;
import br.com.rotacerta.viagem.dominio.ParametrosDeCusto;
import br.com.rotacerta.viagem.dominio.Percurso;
import br.com.rotacerta.viagem.dominio.Viagem;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.assertj.core.groups.Tuple;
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
@DisplayName("Agendamento de viagens: escala e choque de horário")
class ViagemServicoTest {

    private static final Instant AGORA = Instant.parse("2026-12-04T15:00:00Z");
    /** 10/12 das 07:00 às 12:00 em Brasília. */
    private static final Instant SAIDA = Instant.parse("2026-12-10T10:00:00Z");
    private static final Instant RETORNO = Instant.parse("2026-12-10T15:00:00Z");
    private static final ZoneId BRASILIA = ZoneId.of("America/Sao_Paulo");

    @Mock
    private ViagemRepositorio repositorio;
    @Mock
    private VeiculoServico veiculoServico;
    @Mock
    private MotoristaServico motoristaServico;
    @Mock
    private AfastamentoServico afastamentoServico;
    @Mock
    private PassageiroServico passageiroServico;
    @Mock
    private ServicoDeRotas servicoDeRotas;

    private ViagemServico servico;

    private final Veiculo carro = veiculo("V-01", TipoVeiculo.CARRO, 4, CategoriaCnh.B);
    private final Veiculo outroCarro = veiculo("V-02", TipoVeiculo.CARRO, 4, CategoriaCnh.B);
    private final Veiculo caminhao = veiculo("CM-01", TipoVeiculo.CAMINHAO, 2, CategoriaCnh.C);
    private final Motorista joao = motorista("João Silva", CategoriaCnh.B);
    private final Motorista maria = motorista("Maria Souza", CategoriaCnh.D);
    private final Passageiro ana = passageiro("Ana Lima");

    @BeforeEach
    void configurar() {
        TabelaDeDesgaste tabela = new TabelaDeDesgaste(Map.of(
                TipoVeiculo.CARRO, new BigDecimal("0.30"), TipoVeiculo.CAMINHONETE, new BigDecimal("0.55"),
                TipoVeiculo.VAN, new BigDecimal("0.65"), TipoVeiculo.CAMINHAO, new BigDecimal("1.00"),
                TipoVeiculo.GUINCHO, new BigDecimal("0.90")));
        servico = new ViagemServico(repositorio, veiculoServico, motoristaServico, afastamentoServico,
                passageiroServico, servicoDeRotas, tabela, Clock.fixed(AGORA, ZoneOffset.UTC), BRASILIA);

        for (Veiculo veiculo : List.of(carro, outroCarro, caminhao)) {
            when(veiculoServico.buscar(veiculo.id())).thenReturn(veiculo);
        }
        when(motoristaServico.buscar(joao.id())).thenReturn(joao);
        when(motoristaServico.buscar(maria.id())).thenReturn(maria);
        when(passageiroServico.buscarVarios(anyList())).thenAnswer(chamada -> {
            List<UUID> ids = chamada.getArgument(0);
            return ids.stream().map(id -> id.equals(ana.id()) ? ana : passageiro("Passageiro " + id)).toList();
        });
        when(repositorio.salvar(any())).thenAnswer(chamada -> chamada.getArgument(0));
        when(repositorio.ativasQueCruzam(any())).thenReturn(List.of());
        when(afastamentoServico.doMotoristaQueCruzam(any(), any())).thenReturn(List.of());
    }

    @Test
    void agendaComDistanciaManualECalculaCombustivelEDesgaste() {
        Viagem viagem = servico.agendar(comando(carro, joao, List.of(), new BigDecimal("120")));

        // 120 km ÷ 12,5 km/l = 9,6 L × R$ 6,29 = R$ 60,38; desgaste de carro 120 × 0,30 = R$ 36,00
        assertThat(viagem.custoCombustivel().valor()).isEqualByComparingTo("60.38");
        assertThat(viagem.custoDesgaste()).isEqualByComparingTo("36.00");
        assertThat(viagem.percurso().modo()).isEqualTo(ModoDistancia.MANUAL);
        verify(repositorio).salvar(viagem);
        verify(servicoDeRotas, never()).calcular(anyList(), anyBoolean(), any());
    }

    @Test
    void caminhaoCalculaARotaComPerfilDeVeiculoPesado() {
        when(servicoDeRotas.calcular(List.of("Garagem", "Anápolis"), true, PerfilDeRota.PESADO)).thenReturn(
                new Trajeto(List.of(local("Garagem, Goiânia", -16.68), local("Anápolis, GO", -16.33)),
                        new BigDecimal("110.00"), 95));

        Viagem viagem = servico.agendar(comando(caminhao, maria, List.of(), null));

        assertThat(viagem.percurso().distanciaKm()).isEqualByComparingTo("110.00");
        assertThat(viagem.percurso().destinos().get(0).endereco()).isEqualTo("Anápolis, GO");
        assertThat(viagem.custoDesgaste()).isEqualByComparingTo("110.00");
    }

    @Test
    void veiculoEmUsoNoHorarioGeraAvisoComAOutraViagem() {
        Viagem ocupando = outraViagem(carro, maria, List.of(), SAIDA.minusSeconds(3600), RETORNO.minusSeconds(3600));
        when(repositorio.ativasQueCruzam(any())).thenReturn(List.of(ocupando));

        assertThatThrownBy(() -> servico.agendar(comando(carro, joao, List.of(), new BigDecimal("50"))))
                .isInstanceOfSatisfying(ConflitoDeAgendaException.class, erro -> {
                    assertThat(erro.choques()).singleElement().satisfies(choque -> {
                        assertThat(choque.recurso()).isEqualTo(Recurso.VEICULO);
                        assertThat(choque.viagemId()).isEqualTo(ocupando.id());
                        assertThat(choque.mensagem())
                                .isEqualTo("O veículo V-01 já está em uso 10/12 das 06:00 às 11:00 (viagem para Anápolis).");
                    });
                });
        verify(repositorio, never()).salvar(any());
    }

    @Test
    void motoristaEPassageiroOcupadosVoltamJuntosNumaRespostaSo() {
        Viagem ocupando = outraViagem(outroCarro, joao, List.of(ana.id()), SAIDA, RETORNO);
        when(repositorio.ativasQueCruzam(any())).thenReturn(List.of(ocupando));

        assertThatThrownBy(() -> servico.agendar(comando(carro, joao, List.of(ana.id()), new BigDecimal("50"))))
                .isInstanceOfSatisfying(ConflitoDeAgendaException.class, erro -> assertThat(erro.choques())
                        .extracting(Choque::mensagem)
                        .containsExactly(
                                "João Silva já tem viagem 10/12 das 07:00 às 12:00 (V-02 para Anápolis).",
                                "Ana Lima já está em outra viagem 10/12 das 07:00 às 12:00 (V-02 para Anápolis)."));
    }

    @Test
    void outraViagemEmOutroHorarioOuComOutrasPessoasNaoChoca() {
        Viagem mesmoHorarioOutrasPessoas = outraViagem(outroCarro, maria, List.of(), SAIDA, RETORNO);
        when(repositorio.ativasQueCruzam(any())).thenReturn(List.of(mesmoHorarioOutrasPessoas));

        Viagem viagem = servico.agendar(comando(carro, joao, List.of(ana.id()), new BigDecimal("50")));

        assertThat(viagem.passageiroIds()).containsExactly(ana.id());
    }

    @Test
    void naEdicaoAPropriaViagemNaoContaComoChoque() {
        Viagem existente = outraViagem(carro, joao, List.of(), SAIDA, RETORNO);
        when(repositorio.buscar(existente.id())).thenReturn(Optional.of(existente));
        when(repositorio.ativasQueCruzam(any())).thenReturn(List.of(existente));

        Viagem alterada = servico.alterar(existente.id(), comando(carro, joao, List.of(), new BigDecimal("80")));

        assertThat(alterada.percurso().distanciaKm()).isEqualByComparingTo("80.00");
    }

    @Test
    void motoristaAfastadoNaoPodeSerEscalado() {
        Afastamento ferias = Afastamento.registrar(joao.id(), new DadosAfastamento(TipoAfastamento.FERIAS,
                LocalDate.of(2026, 12, 8), LocalDate.of(2026, 12, 15), null), AGORA);
        when(afastamentoServico.doMotoristaQueCruzam(any(), any())).thenReturn(List.of(ferias));

        assertThatThrownBy(() -> servico.agendar(comando(carro, joao, List.of(), new BigDecimal("50"))))
                .isInstanceOf(ConflitoDeAgendaException.class)
                .hasMessage("João Silva está afastado nesse período (férias de 08/12 a 15/12).");
    }

    @Test
    void cnhPrecisaCobrirOQueOVeiculoExige() {
        assertThatThrownBy(() -> servico.agendar(comando(caminhao, joao, List.of(), new BigDecimal("50"))))
                .isInstanceOf(RegraDeNegocioException.class)
                .hasMessage("João Silva tem CNH categoria B e o veículo CM-01 exige categoria C.");
    }

    @Test
    void naoLevaMaisPassageirosQueOsLugaresDoVeiculo() {
        List<UUID> cinco = List.of(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(),
                UUID.randomUUID());

        assertThatThrownBy(() -> servico.agendar(comando(carro, joao, cinco, new BigDecimal("50"))))
                .isInstanceOf(RegraDeNegocioException.class)
                .hasMessage("O veículo V-01 tem 4 lugares para passageiros e a viagem tem 5.");
    }

    @Test
    void edicaoReaproveitaARotaQuandoOsLocaisNaoMudam() {
        Percurso calculado = new Percurso(new Local("Garagem", -16.68, -49.25),
                List.of(new Local("Anápolis", -16.33, -48.95)), true,
                new BigDecimal("110"), 95, ModoDistancia.ROTA_CALCULADA);
        Viagem existente = Viagem.agendar(new DadosViagem(carro.id(), joao.id(), List.of(), SAIDA, RETORNO, null),
                calculado, parametros(), AGORA);
        when(repositorio.buscar(existente.id())).thenReturn(Optional.of(existente));

        servico.alterar(existente.id(), comando(carro, joao, List.of(), null));

        verify(servicoDeRotas, never()).calcular(anyList(), anyBoolean(), any());
    }

    @Test
    void disponibilidadeListaQuemEstaOcupadoEPorQue() {
        Viagem ocupando = outraViagem(outroCarro, maria, List.of(ana.id()), SAIDA, RETORNO);
        Afastamento folga = Afastamento.registrar(joao.id(), new DadosAfastamento(TipoAfastamento.FOLGA,
                LocalDate.of(2026, 12, 10), LocalDate.of(2026, 12, 10), null), AGORA);
        when(repositorio.ativasQueCruzam(any())).thenReturn(List.of(ocupando));
        when(afastamentoServico.queCruzam(any())).thenReturn(List.of(folga));

        List<Ocupacao> ocupacoes = servico.disponibilidade(Viagem.periodoDe(SAIDA, RETORNO), null);

        assertThat(ocupacoes).extracting(Ocupacao::recurso, Ocupacao::recursoId).containsExactly(
                Tuple.tuple(Recurso.VEICULO, outroCarro.id()),
                Tuple.tuple(Recurso.MOTORISTA, maria.id()),
                Tuple.tuple(Recurso.PASSAGEIRO, ana.id()),
                Tuple.tuple(Recurso.MOTORISTA, joao.id()));
        assertThat(ocupacoes.get(3).motivo()).isEqualTo("Afastado: folga em 10/12");
    }

    @Test
    void veiculoEmManutencaoNaoEntraNaViagem() {
        carro.marcarIndisponivel(MotivoIndisponibilidade.MANUTENCAO, AGORA, null);

        assertThatThrownBy(() -> servico.agendar(comando(carro, joao, List.of(), new BigDecimal("50"))))
                .isInstanceOfSatisfying(ConflitoDeAgendaException.class, erro -> assertThat(erro.choques())
                        .singleElement().satisfies(choque -> {
                            assertThat(choque.recurso()).isEqualTo(Recurso.VEICULO);
                            assertThat(choque.mensagem())
                                    .isEqualTo("O veículo V-01 está em manutenção desde 04/12 às 12:00.");
                        }));
        verify(repositorio, never()).salvar(any());
    }

    @Test
    void manutencaoComPrevisaoAntesDaSaidaNaoAtrapalha() {
        carro.marcarIndisponivel(MotivoIndisponibilidade.MANUTENCAO, AGORA, SAIDA);

        Viagem viagem = servico.agendar(comando(carro, joao, List.of(), new BigDecimal("50")));

        assertThat(viagem.veiculoId()).isEqualTo(carro.id());
    }

    @Test
    void portariaRepetidaEhRecusada() {
        when(repositorio.existePortaria(eq("75"), any())).thenReturn(true);
        ViagemComando comPortaria = comandoComPortaria(" 75 ");

        assertThatThrownBy(() -> servico.agendar(comPortaria))
                .isInstanceOf(ConflitoException.class)
                .hasMessage("Já existe uma viagem com a portaria 75.");
        verify(repositorio, never()).salvar(any());
    }

    @Test
    void proximaPortariaEhOMaiorNumeroMaisUm() {
        when(repositorio.maiorPortariaNumerica()).thenReturn(Optional.of(75L));
        assertThat(servico.proximaPortaria()).isEqualTo("76");

        when(repositorio.maiorPortariaNumerica()).thenReturn(Optional.empty());
        assertThat(servico.proximaPortaria()).isEqualTo("1");
    }

    @Test
    void trocarVeiculoEMotoristaNaListaMantemLocaisHorariosECombustivel() {
        Viagem existente = outraViagem(carro, joao, List.of(ana.id()), SAIDA, RETORNO);
        when(repositorio.buscar(existente.id())).thenReturn(Optional.of(existente));

        Viagem trocada = servico.trocarEscala(existente.id(), outroCarro.id(), maria.id());

        assertThat(trocada.veiculoId()).isEqualTo(outroCarro.id());
        assertThat(trocada.motoristaId()).isEqualTo(maria.id());
        assertThat(trocada.passageiroIds()).containsExactly(ana.id());
        assertThat(trocada.saida()).isEqualTo(SAIDA);
        assertThat(trocada.retorno()).isEqualTo(RETORNO);
        assertThat(trocada.percurso().distanciaKm()).isEqualByComparingTo("110");
        assertThat(trocada.parametros().combustivel()).isEqualTo(TipoCombustivel.GASOLINA);
        verify(servicoDeRotas, never()).calcular(anyList(), anyBoolean(), any());
    }

    @Test
    void trocarParaVeiculoOcupadoVoltaComOChoque() {
        Viagem existente = outraViagem(carro, joao, List.of(), SAIDA, RETORNO);
        Viagem ocupando = outraViagem(outroCarro, maria, List.of(), SAIDA, RETORNO);
        when(repositorio.buscar(existente.id())).thenReturn(Optional.of(existente));
        when(repositorio.ativasQueCruzam(any())).thenReturn(List.of(existente, ocupando));

        assertThatThrownBy(() -> servico.trocarEscala(existente.id(), outroCarro.id(), null))
                .isInstanceOf(ConflitoDeAgendaException.class)
                .hasMessage("O veículo V-02 já está em uso 10/12 das 07:00 às 12:00 (viagem para Anápolis).");
    }

    @Test
    void registrarRetornoEncerraAViagemAgora() {
        Viagem emAndamento = outraViagem(carro, joao, List.of(), AGORA.minusSeconds(3600), AGORA.plusSeconds(7200));
        when(repositorio.buscar(emAndamento.id())).thenReturn(Optional.of(emAndamento));

        Viagem encerrada = servico.registrarRetorno(emAndamento.id());

        assertThat(encerrada.retorno()).isEqualTo(AGORA);
        verify(repositorio).salvar(emAndamento);
    }

    @Test
    void disponibilidadeAvisaDoVeiculoEmManutencao() {
        carro.marcarIndisponivel(MotivoIndisponibilidade.MANUTENCAO, AGORA, null);
        when(veiculoServico.listar(false)).thenReturn(List.of(carro, outroCarro));

        List<Ocupacao> ocupacoes = servico.disponibilidade(Viagem.periodoDe(SAIDA, RETORNO), null);

        assertThat(ocupacoes).singleElement().satisfies(ocupacao -> {
            assertThat(ocupacao.recurso()).isEqualTo(Recurso.VEICULO);
            assertThat(ocupacao.recursoId()).isEqualTo(carro.id());
            assertThat(ocupacao.viagemId()).isNull();
            assertThat(ocupacao.motivo()).isEqualTo("Em manutenção desde 04/12 às 12:00");
        });
    }

    private ViagemComando comandoComPortaria(String portaria) {
        return new ViagemComando(carro.id(), joao.id(), List.of(), SAIDA, RETORNO, "Garagem", List.of("Anápolis"),
                true, new BigDecimal("50"), TipoCombustivel.GASOLINA, new BigDecimal("6.29"), null, portaria);
    }

    private static ViagemComando comando(Veiculo veiculo, Motorista motorista, List<UUID> passageiros,
                                         BigDecimal distanciaManual) {
        TipoCombustivel combustivel = veiculo.tipo() == TipoVeiculo.CAMINHAO ? TipoCombustivel.DIESEL
                : TipoCombustivel.GASOLINA;
        List<String> enderecos = List.of("Garagem", "Anápolis");
        return new ViagemComando(veiculo.id(), motorista.id(), passageiros, SAIDA, RETORNO, enderecos.get(0),
                enderecos.subList(1, 2), true, distanciaManual, combustivel, new BigDecimal("6.29"), null);
    }

    private Viagem outraViagem(Veiculo veiculo, Motorista motorista, List<UUID> passageiros, Instant saida,
                               Instant retorno) {
        return Viagem.agendar(new DadosViagem(veiculo.id(), motorista.id(), passageiros, saida, retorno, null),
                Percurso.manual("Garagem", List.of("Anápolis, GO, Brasil"), true, new BigDecimal("110")),
                parametros(), AGORA);
    }

    private static ParametrosDeCusto parametros() {
        return new ParametrosDeCusto(TipoCombustivel.GASOLINA, new BigDecimal("6.29"), new BigDecimal("12.5"),
                new BigDecimal("0.30"));
    }

    private static Veiculo veiculo(String prefixo, TipoVeiculo tipo, int lugares, CategoriaCnh cnh) {
        return Veiculo.cadastrar(new DadosVeiculo(prefixo, tipo, null, null, null, null, lugares, cnh,
                Map.of(TipoCombustivel.GASOLINA, new BigDecimal("12.5"), TipoCombustivel.DIESEL, new BigDecimal("4"))),
                AGORA);
    }

    private static Motorista motorista(String nome, CategoriaCnh categoria) {
        return Motorista.cadastrar(new DadosMotorista(nome, null, categoria, LocalDate.of(2030, 1, 1)), AGORA);
    }

    private static Passageiro passageiro(String nome) {
        return Passageiro.cadastrar(new DadosPassageiro(nome, null, null), AGORA);
    }

    private static LocalEncontrado local(String nome, double latitude) {
        return new LocalEncontrado(nome, new Coordenada(latitude, -49.0));
    }
}
