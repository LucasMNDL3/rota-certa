package br.com.rotacerta.relatorio.aplicacao;

import br.com.rotacerta.compartilhado.dominio.RegraDeNegocioException;
import br.com.rotacerta.corrida.aplicacao.CorridaServico;
import br.com.rotacerta.corrida.dominio.Corrida;
import br.com.rotacerta.despesa.aplicacao.DespesaServico;
import br.com.rotacerta.despesa.dominio.Despesa;
import br.com.rotacerta.jornada.aplicacao.JornadaServico;
import br.com.rotacerta.jornada.dominio.Jornada;
import br.com.rotacerta.relatorio.dominio.ResumoDiario;
import br.com.rotacerta.relatorio.dominio.ResumoFinanceiro;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Resumo da jornada (RF12) e do período (RF13). */
@Service
public class RelatorioServico {

    static final long DIAS_MAXIMOS_PERIODO = 366;

    private final JornadaServico jornadaServico;
    private final CorridaServico corridaServico;
    private final DespesaServico despesaServico;

    public RelatorioServico(JornadaServico jornadaServico, CorridaServico corridaServico,
                            DespesaServico despesaServico) {
        this.jornadaServico = jornadaServico;
        this.corridaServico = corridaServico;
        this.despesaServico = despesaServico;
    }

    @Transactional(readOnly = true)
    public ResumoDaJornada resumoDaJornada(UUID entregadorId, UUID jornadaId) {
        Jornada jornada = jornadaServico.buscar(entregadorId, jornadaId);
        ResumoFinanceiro resumo = ResumoFinanceiro.consolidar(
                corridaServico.listarDaJornada(entregadorId, jornadaId),
                despesaServico.listarDaJornada(entregadorId, jornadaId));
        return new ResumoDaJornada(jornada, resumo);
    }

    /** Totais do período e um resumo por dia trabalhado, em ordem cronológica. */
    @Transactional(readOnly = true)
    public ResumoDoPeriodo resumoDoPeriodo(UUID entregadorId, LocalDate de, LocalDate ate) {
        validarPeriodo(de, ate);

        List<Jornada> jornadas = jornadaServico.listar(entregadorId, de, ate);
        List<UUID> ids = jornadas.stream().map(Jornada::id).toList();
        List<Corrida> corridas = corridaServico.listarDasJornadas(entregadorId, ids);
        List<Despesa> despesas = despesaServico.listarDasJornadas(entregadorId, ids);

        Map<UUID, List<Corrida>> corridasPorJornada = corridas.stream()
                .collect(Collectors.groupingBy(Corrida::jornadaId));
        Map<UUID, List<Despesa>> despesasPorJornada = despesas.stream()
                .collect(Collectors.groupingBy(Despesa::jornadaId));

        List<ResumoDiario> dias = jornadas.stream()
                .sorted(Comparator.comparing(Jornada::data))
                .map(jornada -> new ResumoDiario(jornada.data(), jornada.id(), ResumoFinanceiro.consolidar(
                        corridasPorJornada.getOrDefault(jornada.id(), List.of()),
                        despesasPorJornada.getOrDefault(jornada.id(), List.of()))))
                .toList();

        return new ResumoDoPeriodo(de, ate, jornadas.size(), ResumoFinanceiro.consolidar(corridas, despesas), dias);
    }

    /** O período tem no máximo 366 dias (RN13). */
    private static void validarPeriodo(LocalDate de, LocalDate ate) {
        if (de == null || ate == null) {
            throw new RegraDeNegocioException("Informe o início e o fim do período.");
        }
        if (de.isAfter(ate)) {
            throw new RegraDeNegocioException("A data inicial deve ser anterior ou igual à data final.");
        }
        if (ChronoUnit.DAYS.between(de, ate) + 1 > DIAS_MAXIMOS_PERIODO) {
            throw new RegraDeNegocioException("O período pode ter no máximo " + DIAS_MAXIMOS_PERIODO + " dias.");
        }
    }

    public record ResumoDaJornada(Jornada jornada, ResumoFinanceiro resumo) {
    }

    public record ResumoDoPeriodo(LocalDate de, LocalDate ate, int diasTrabalhados, ResumoFinanceiro total,
                                  List<ResumoDiario> dias) {
    }
}
