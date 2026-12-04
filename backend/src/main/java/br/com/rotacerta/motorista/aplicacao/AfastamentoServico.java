package br.com.rotacerta.motorista.aplicacao;

import br.com.rotacerta.compartilhado.dominio.Periodo;
import br.com.rotacerta.compartilhado.dominio.RegraDeNegocioException;
import br.com.rotacerta.compartilhado.excecao.ConflitoDeAgendaException;
import br.com.rotacerta.compartilhado.excecao.ConflitoDeAgendaException.Choque;
import br.com.rotacerta.compartilhado.excecao.ConflitoDeAgendaException.Recurso;
import br.com.rotacerta.compartilhado.excecao.ConflitoException;
import br.com.rotacerta.compartilhado.excecao.RecursoNaoEncontradoException;
import br.com.rotacerta.motorista.aplicacao.porta.AfastamentoRepositorio;
import br.com.rotacerta.motorista.aplicacao.porta.ViagensDoMotorista;
import br.com.rotacerta.motorista.aplicacao.porta.ViagensDoMotorista.ViagemMarcada;
import br.com.rotacerta.motorista.dominio.Afastamento;
import br.com.rotacerta.motorista.dominio.DadosAfastamento;
import br.com.rotacerta.motorista.dominio.Motorista;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Casos de uso de afastamentos de motoristas (RF04, RN13, RN14). */
@Service
public class AfastamentoServico {

    static final long DIAS_MAXIMOS_CONSULTA = 366;

    private final AfastamentoRepositorio repositorio;
    private final MotoristaServico motoristaServico;
    private final ViagensDoMotorista viagensDoMotorista;
    private final Clock relogio;
    private final ZoneId fuso;

    public AfastamentoServico(AfastamentoRepositorio repositorio, MotoristaServico motoristaServico,
                              ViagensDoMotorista viagensDoMotorista, Clock relogio, ZoneId fuso) {
        this.repositorio = repositorio;
        this.motoristaServico = motoristaServico;
        this.viagensDoMotorista = viagensDoMotorista;
        this.relogio = relogio;
        this.fuso = fuso;
    }

    @Transactional
    public Afastamento registrar(UUID motoristaId, DadosAfastamento dados) {
        Motorista motorista = motoristaServico.buscar(motoristaId);
        Afastamento afastamento = Afastamento.registrar(motorista.id(), dados, relogio.instant());
        garantirAgendaLivre(motorista, afastamento);
        return repositorio.salvar(afastamento);
    }

    @Transactional
    public Afastamento atualizar(UUID motoristaId, UUID afastamentoId, DadosAfastamento dados) {
        Motorista motorista = motoristaServico.buscar(motoristaId);
        Afastamento afastamento = buscar(motoristaId, afastamentoId);
        afastamento.atualizar(dados);
        garantirAgendaLivre(motorista, afastamento);
        return repositorio.salvar(afastamento);
    }

    @Transactional
    public void excluir(UUID motoristaId, UUID afastamentoId) {
        repositorio.excluir(buscar(motoristaId, afastamentoId));
    }

    @Transactional(readOnly = true)
    public List<Afastamento> listarDoMotorista(UUID motoristaId) {
        motoristaServico.buscar(motoristaId); // 404 se o motorista não existir
        return repositorio.listarDoMotorista(motoristaId);
    }

    /** Afastamentos de todos os motoristas com algum dia no intervalo (agenda). */
    @Transactional(readOnly = true)
    public List<Afastamento> listarNoPeriodo(LocalDate de, LocalDate ate) {
        if (de == null || ate == null || de.isAfter(ate)) {
            throw new RegraDeNegocioException("Informe um período válido: a data inicial deve vir antes da final.");
        }
        if (ChronoUnit.DAYS.between(de, ate) + 1 > DIAS_MAXIMOS_CONSULTA) {
            throw new RegraDeNegocioException("Consulte no máximo " + DIAS_MAXIMOS_CONSULTA + " dias por vez.");
        }
        return repositorio.listarQueCruzam(de, ate);
    }

    /** Afastamentos de qualquer motorista que tenham algum dia dentro do período (horário). */
    @Transactional(readOnly = true)
    public List<Afastamento> queCruzam(Periodo periodo) {
        return repositorio.listarQueCruzam(primeiroDia(periodo), periodo.ultimoDia(fuso));
    }

    /** Afastamentos do motorista que tenham algum dia dentro do período (horário). */
    @Transactional(readOnly = true)
    public List<Afastamento> doMotoristaQueCruzam(UUID motoristaId, Periodo periodo) {
        return repositorio.listarDoMotoristaQueCruzam(motoristaId, primeiroDia(periodo), periodo.ultimoDia(fuso));
    }

    private Afastamento buscar(UUID motoristaId, UUID afastamentoId) {
        return repositorio.buscar(afastamentoId)
                .filter(afastamento -> afastamento.motoristaId().equals(motoristaId))
                .orElseThrow(() -> new RecursoNaoEncontradoException("Afastamento"));
    }

    /**
     * Um motorista não tem dois afastamentos no mesmo dia e não pode ser afastado num período em que já está
     * escalado: primeiro troca-se o motorista das viagens, depois registra-se o afastamento (RN14).
     */
    private void garantirAgendaLivre(Motorista motorista, Afastamento afastamento) {
        repositorio.listarDoMotoristaQueCruzam(motorista.id(), afastamento.inicio(), afastamento.fim()).stream()
                .filter(outro -> !outro.id().equals(afastamento.id()))
                .findFirst()
                .ifPresent(outro -> {
                    throw new ConflitoException("%s já tem %s nesse período."
                            .formatted(motorista.nome(), outro.descrever()));
                });

        List<ViagemMarcada> viagens = viagensDoMotorista.marcadasNoPeriodo(motorista.id(), afastamento.periodo(fuso));
        if (!viagens.isEmpty()) {
            throw new ConflitoDeAgendaException(viagens.stream()
                    .map(viagem -> new Choque(Recurso.MOTORISTA, motorista.id(), viagem.id(),
                            "%s tem viagem marcada %s (%s para %s). Troque o motorista dessa viagem antes de registrar o afastamento."
                                    .formatted(motorista.nome(), viagem.periodo().descrever(fuso),
                                            viagem.prefixoVeiculo(), viagem.destinos())))
                    .toList());
        }
    }

    private LocalDate primeiroDia(Periodo periodo) {
        return periodo.inicio().atZone(fuso).toLocalDate();
    }
}
