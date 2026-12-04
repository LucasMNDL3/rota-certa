package br.com.rotacerta.viagem.aplicacao;

import br.com.rotacerta.compartilhado.dominio.Periodo;
import br.com.rotacerta.compartilhado.dominio.RegraDeNegocioException;
import br.com.rotacerta.compartilhado.excecao.ConflitoDeAgendaException;
import br.com.rotacerta.compartilhado.excecao.ConflitoDeAgendaException.Choque;
import br.com.rotacerta.compartilhado.excecao.ConflitoDeAgendaException.Recurso;
import br.com.rotacerta.compartilhado.excecao.ConflitoException;
import br.com.rotacerta.compartilhado.excecao.RecursoNaoEncontradoException;
import br.com.rotacerta.mapa.aplicacao.ServicoDeRotas;
import br.com.rotacerta.mapa.dominio.LocalEncontrado;
import br.com.rotacerta.mapa.dominio.PerfilDeRota;
import br.com.rotacerta.mapa.dominio.Trajeto;
import br.com.rotacerta.motorista.aplicacao.AfastamentoServico;
import br.com.rotacerta.motorista.aplicacao.MotoristaServico;
import br.com.rotacerta.motorista.dominio.Afastamento;
import br.com.rotacerta.motorista.dominio.Motorista;
import br.com.rotacerta.passageiro.aplicacao.PassageiroServico;
import br.com.rotacerta.passageiro.dominio.Passageiro;
import br.com.rotacerta.veiculo.aplicacao.VeiculoServico;
import br.com.rotacerta.veiculo.dominio.TabelaDeDesgaste;
import br.com.rotacerta.veiculo.dominio.Veiculo;
import br.com.rotacerta.viagem.aplicacao.porta.ViagemRepositorio;
import br.com.rotacerta.viagem.dominio.Local;
import br.com.rotacerta.viagem.dominio.ModoDistancia;
import br.com.rotacerta.viagem.dominio.ParametrosDeCusto;
import br.com.rotacerta.viagem.dominio.Percurso;
import br.com.rotacerta.viagem.dominio.Viagem;
import java.time.Clock;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Casos de uso de viagens (RF06 a RF11, RF15, RF17, RF21): agendar, alterar, trocar veículo ou motorista,
 * registrar o retorno, cancelar, excluir, simular o custo e consultar a disponibilidade da agenda.
 *
 * <p>Toda gravação passa por {@link #garantirEscalaValida}, que confere as regras que dependem de outros
 * cadastros e das outras viagens. O banco repete as regras de veículo e motorista com restrições de exclusão,
 * para o caso de duas gravações simultâneas (ADR 0011).
 */
@Service
public class ViagemServico {

    static final long DIAS_MAXIMOS_CONSULTA = 366;

    private final ViagemRepositorio repositorio;
    private final VeiculoServico veiculoServico;
    private final MotoristaServico motoristaServico;
    private final AfastamentoServico afastamentoServico;
    private final PassageiroServico passageiroServico;
    private final ServicoDeRotas servicoDeRotas;
    private final TabelaDeDesgaste tabelaDeDesgaste;
    private final Clock relogio;
    private final ZoneId fuso;

    public ViagemServico(ViagemRepositorio repositorio, VeiculoServico veiculoServico,
                         MotoristaServico motoristaServico, AfastamentoServico afastamentoServico,
                         PassageiroServico passageiroServico, ServicoDeRotas servicoDeRotas,
                         TabelaDeDesgaste tabelaDeDesgaste, Clock relogio, ZoneId fuso) {
        this.repositorio = repositorio;
        this.veiculoServico = veiculoServico;
        this.motoristaServico = motoristaServico;
        this.afastamentoServico = afastamentoServico;
        this.passageiroServico = passageiroServico;
        this.servicoDeRotas = servicoDeRotas;
        this.tabelaDeDesgaste = tabelaDeDesgaste;
        this.relogio = relogio;
        this.fuso = fuso;
    }

    /** Calcula percurso e custo sem salvar e sem conferir a agenda, para o administrador revisar antes (RF11). */
    @Transactional(readOnly = true)
    public Viagem simular(ViagemComando comando) {
        Veiculo veiculo = veiculoServico.buscar(comando.veiculoId());
        if (comando.motoristaId() != null) {
            motoristaServico.buscar(comando.motoristaId()); // 404 se o motorista não existir
        }
        return Viagem.agendar(comando.dados(), percurso(comando, veiculo, null), parametros(comando, veiculo),
                relogio.instant());
    }

    @Transactional
    public Viagem agendar(ViagemComando comando) {
        Veiculo veiculo = veiculoServico.buscar(comando.veiculoId());
        Viagem viagem = Viagem.agendar(comando.dados(), percurso(comando, veiculo, null),
                parametros(comando, veiculo), relogio.instant());
        garantirPortariaLivre(viagem);
        garantirEscalaValida(viagem, veiculo);
        return repositorio.salvar(viagem);
    }

    /** Edita a viagem; a rota só é recalculada no mapa se os locais ou o veículo mudarem. */
    @Transactional
    public Viagem alterar(UUID viagemId, ViagemComando comando) {
        Viagem viagem = buscar(viagemId);
        Veiculo veiculo = veiculoServico.buscar(comando.veiculoId());
        Percurso atual = viagem.veiculoId().equals(veiculo.id()) ? viagem.percurso() : null;
        viagem.alterar(comando.dados(), percurso(comando, veiculo, atual), parametros(comando, veiculo));
        garantirPortariaLivre(viagem);
        garantirEscalaValida(viagem, veiculo);
        return repositorio.salvar(viagem);
    }

    /**
     * Troca o veículo e/ou o motorista sem abrir o formulário, direto na lista de portarias (RF17).
     * Passa pelas mesmas regras de uma edição; {@code null} mantém o que já estava.
     */
    @Transactional
    public Viagem trocarEscala(UUID viagemId, UUID veiculoId, UUID motoristaId) {
        Viagem viagem = buscar(viagemId);
        return alterar(viagemId, ViagemComando.trocandoEscala(viagem, veiculoId, motoristaId));
    }

    /** O veículo voltou antes do previsto: encerra a viagem agora e libera a agenda (RN32). */
    @Transactional
    public Viagem registrarRetorno(UUID viagemId) {
        Viagem viagem = buscar(viagemId);
        viagem.registrarRetorno(relogio.instant());
        return repositorio.salvar(viagem);
    }

    /** Próximo número de portaria: o maior número já usado mais um, ou 1 na primeira viagem (RN29). */
    @Transactional(readOnly = true)
    public String proximaPortaria() {
        return String.valueOf(repositorio.maiorPortariaNumerica().orElse(0L) + 1);
    }

    @Transactional
    public Viagem cancelar(UUID viagemId, String motivo) {
        Viagem viagem = buscar(viagemId);
        viagem.cancelar(motivo, relogio.instant());
        return repositorio.salvar(viagem);
    }

    /** Apaga a viagem e as despesas dela. Para manter o histórico, prefira cancelar. */
    @Transactional
    public void excluir(UUID viagemId) {
        repositorio.excluir(buscar(viagemId));
    }

    @Transactional(readOnly = true)
    public Viagem buscar(UUID viagemId) {
        return repositorio.buscar(viagemId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Viagem"));
    }

    /** Viagens com algum instante entre o primeiro e o último dia do filtro, em ordem de saída. */
    @Transactional(readOnly = true)
    public List<Viagem> listar(FiltroDeViagens filtro) {
        if (filtro.de() == null || filtro.ate() == null || filtro.de().isAfter(filtro.ate())) {
            throw new RegraDeNegocioException("Informe um período válido: a data inicial deve vir antes da final.");
        }
        if (ChronoUnit.DAYS.between(filtro.de(), filtro.ate()) + 1 > DIAS_MAXIMOS_CONSULTA) {
            throw new RegraDeNegocioException("Consulte no máximo " + DIAS_MAXIMOS_CONSULTA + " dias por vez.");
        }
        return repositorio.listarQueCruzam(Periodo.dosDias(filtro.de(), filtro.ate(), fuso), filtro.incluirCanceladas())
                .stream()
                .filter(viagem -> filtro.veiculoId() == null || viagem.veiculoId().equals(filtro.veiculoId()))
                .filter(viagem -> filtro.motoristaId() == null || viagem.motoristaId().equals(filtro.motoristaId()))
                .filter(viagem -> filtro.passageiroId() == null || viagem.levaPassageiro(filtro.passageiroId()))
                .toList();
    }

    /**
     * Quem está ocupado no período: veículos, motoristas e passageiros em outras viagens, motoristas afastados
     * e veículos marcados como em uso ou em manutenção (RN30).
     *
     * @param ignorarViagemId a própria viagem, quando ela está sendo editada
     */
    @Transactional(readOnly = true)
    public List<Ocupacao> disponibilidade(Periodo periodo, UUID ignorarViagemId) {
        List<Ocupacao> ocupacoes = new ArrayList<>();
        for (Viagem viagem : outrasQueOcupam(periodo, ignorarViagemId)) {
            String motivo = "Em viagem para %s, %s".formatted(viagem.percurso().descreverDestinos(),
                    viagem.periodo().descrever(fuso));
            ocupacoes.add(new Ocupacao(Recurso.VEICULO, viagem.veiculoId(), viagem.id(), motivo));
            ocupacoes.add(new Ocupacao(Recurso.MOTORISTA, viagem.motoristaId(), viagem.id(), motivo));
            viagem.passageiroIds().forEach(passageiroId ->
                    ocupacoes.add(new Ocupacao(Recurso.PASSAGEIRO, passageiroId, viagem.id(), motivo)));
        }
        for (Afastamento afastamento : afastamentoServico.queCruzam(periodo)) {
            ocupacoes.add(new Ocupacao(Recurso.MOTORISTA, afastamento.motoristaId(), null,
                    "Afastado: " + afastamento.descrever()));
        }
        for (Veiculo veiculo : veiculoServico.listar(false)) {
            veiculo.indisponivelDurante(periodo).ifPresent(marcada -> ocupacoes.add(new Ocupacao(
                    Recurso.VEICULO, veiculo.id(), null, capitalizar(marcada.descrever(fuso)))));
        }
        return ocupacoes;
    }

    /**
     * Regras que dependem de outros cadastros e da agenda:
     * cadastros ativos (RN05), CNH (RN11, RN12), lotação (RN03), veículo em uso ou em manutenção (RN30),
     * afastamento (RN13) e choque de horário do veículo, do motorista e dos passageiros (RN20 a RN22).
     * Os choques são reunidos numa resposta só.
     */
    private void garantirEscalaValida(Viagem viagem, Veiculo veiculo) {
        veiculo.garantirAtivo();
        Motorista motorista = motoristaServico.buscar(viagem.motoristaId());
        motorista.garantirAtivo();
        motorista.garantirHabilitadoPara(veiculo.categoriaCnh(), veiculo.prefixo(), viagem.periodo().ultimoDia(fuso));
        List<Passageiro> passageiros = passageiroServico.buscarVarios(viagem.passageiroIds());
        passageiros.forEach(Passageiro::garantirAtivo);
        veiculo.garantirLugaresPara(passageiros.size());

        List<Choque> choques = new ArrayList<>();
        veiculo.indisponivelDurante(viagem.periodo()).ifPresent(marcada -> choques.add(new Choque(
                Recurso.VEICULO, veiculo.id(), null,
                "O veículo %s está %s.".formatted(veiculo.prefixo(), marcada.descrever(fuso)))));
        for (Afastamento afastamento : afastamentoServico.doMotoristaQueCruzam(motorista.id(), viagem.periodo())) {
            choques.add(new Choque(Recurso.MOTORISTA, motorista.id(), null,
                    "%s está afastado nesse período (%s).".formatted(motorista.nome(), afastamento.descrever())));
        }

        Map<UUID, String> prefixos = new HashMap<>();
        for (Viagem outra : outrasQueOcupam(viagem.periodo(), viagem.id())) {
            String quando = outra.periodo().descrever(fuso);
            String destinos = outra.percurso().descreverDestinos();
            String prefixo = prefixos.computeIfAbsent(outra.veiculoId(),
                    id -> veiculoServico.buscar(id).prefixo());

            if (outra.veiculoId().equals(veiculo.id())) {
                choques.add(new Choque(Recurso.VEICULO, veiculo.id(), outra.id(),
                        "O veículo %s já está em uso %s (viagem para %s).".formatted(prefixo, quando, destinos)));
            }
            if (outra.motoristaId().equals(motorista.id())) {
                choques.add(new Choque(Recurso.MOTORISTA, motorista.id(), outra.id(),
                        "%s já tem viagem %s (%s para %s).".formatted(motorista.nome(), quando, prefixo, destinos)));
            }
            for (Passageiro passageiro : passageiros) {
                if (outra.levaPassageiro(passageiro.id())) {
                    choques.add(new Choque(Recurso.PASSAGEIRO, passageiro.id(), outra.id(),
                            "%s já está em outra viagem %s (%s para %s)."
                                    .formatted(passageiro.nome(), quando, prefixo, destinos)));
                }
            }
        }
        if (!choques.isEmpty()) {
            throw new ConflitoDeAgendaException(choques);
        }
    }

    /** Duas viagens não têm a mesma portaria (RN29). */
    private void garantirPortariaLivre(Viagem viagem) {
        if (viagem.portaria() != null && repositorio.existePortaria(viagem.portaria(), viagem.id())) {
            throw new ConflitoException("Já existe uma viagem com a portaria " + viagem.portaria() + ".");
        }
    }

    private static String capitalizar(String texto) {
        return texto.isEmpty() ? texto : Character.toUpperCase(texto.charAt(0)) + texto.substring(1);
    }

    private List<Viagem> outrasQueOcupam(Periodo periodo, UUID ignorarViagemId) {
        return repositorio.ativasQueCruzam(periodo).stream()
                .filter(viagem -> !viagem.id().equals(ignorarViagemId))
                .toList();
    }

    /**
     * Distância informada à mão (RF10) ou calculada pelo mapa (RF08). Na edição, reaproveita a rota atual
     * quando os locais e o veículo não mudaram, para não gastar a cota da API de mapas.
     */
    private Percurso percurso(ViagemComando comando, Veiculo veiculo, Percurso atual) {
        if (comando.distanciaKm() != null) {
            return Percurso.manual(comando.origem(), comando.destinos(), comando.retornaAOrigem(),
                    comando.distanciaKm());
        }
        List<String> enderecos = comando.enderecos();
        if (atual != null && atual.modo() == ModoDistancia.ROTA_CALCULADA
                && atual.retornaAOrigem() == comando.retornaAOrigem() && atual.enderecos().equals(enderecos)) {
            return atual;
        }
        PerfilDeRota perfil = veiculo.tipo().pesado() ? PerfilDeRota.PESADO : PerfilDeRota.CARRO;
        Trajeto trajeto = servicoDeRotas.calcular(enderecos, comando.retornaAOrigem(), perfil);
        List<Local> locais = trajeto.paradas().stream().map(ViagemServico::paraLocal).toList();
        return new Percurso(locais.get(0), locais.subList(1, locais.size()), comando.retornaAOrigem(),
                trajeto.distanciaKm(), trajeto.duracaoMinutos(), ModoDistancia.ROTA_CALCULADA);
    }

    /** O consumo é o do veículo no combustível escolhido; o desgaste, a média do tipo do veículo (RN06, RN25). */
    private ParametrosDeCusto parametros(ViagemComando comando, Veiculo veiculo) {
        if (comando.combustivel() == null) {
            throw new RegraDeNegocioException("Escolha o combustível da viagem.");
        }
        return new ParametrosDeCusto(comando.combustivel(), comando.precoLitro(),
                veiculo.consumoPara(comando.combustivel()), tabelaDeDesgaste.porKm(veiculo.tipo()));
    }

    private static Local paraLocal(LocalEncontrado local) {
        return new Local(local.endereco(), local.coordenada().latitude(), local.coordenada().longitude());
    }
}
