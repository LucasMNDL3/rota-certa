package br.com.rotacerta.relatorio.aplicacao;

import br.com.rotacerta.relatorio.dominio.ResumoDeCustos;
import br.com.rotacerta.viagem.aplicacao.DespesaServico;
import br.com.rotacerta.viagem.aplicacao.FiltroDeViagens;
import br.com.rotacerta.viagem.aplicacao.ViagemServico;
import br.com.rotacerta.viagem.dominio.Despesa;
import br.com.rotacerta.viagem.dominio.Viagem;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Custos da frota num período (RF16): totais, por veículo, por motorista e por dia.
 * Cada viagem entra no dia da saída, mesmo que volte no dia seguinte.
 */
@Service
public class RelatorioServico {

    private final ViagemServico viagemServico;
    private final DespesaServico despesaServico;
    private final ZoneId fuso;

    public RelatorioServico(ViagemServico viagemServico, DespesaServico despesaServico, ZoneId fuso) {
        this.viagemServico = viagemServico;
        this.despesaServico = despesaServico;
        this.fuso = fuso;
    }

    @Transactional(readOnly = true)
    public ResumoDoPeriodo resumoDoPeriodo(LocalDate de, LocalDate ate) {
        List<Viagem> viagens = viagemServico.listar(new FiltroDeViagens(de, ate, null, null, null, false)).stream()
                .filter(viagem -> saiuEntre(viagem, de, ate))
                .toList();
        List<Despesa> despesas = despesaServico.listarDasViagens(viagens.stream().map(Viagem::id).toList());

        Map<UUID, List<Viagem>> porVeiculo = agrupar(viagens, Viagem::veiculoId);
        Map<UUID, List<Viagem>> porMotorista = agrupar(viagens, Viagem::motoristaId);
        Map<LocalDate, List<Viagem>> porDia = viagens.stream()
                .collect(Collectors.groupingBy(this::diaDaSaida, TreeMap::new, Collectors.toList()));

        return new ResumoDoPeriodo(
                de,
                ate,
                ResumoDeCustos.consolidar(viagens, despesas),
                porVeiculo.entrySet().stream()
                        .map(grupo -> new ResumoDoPeriodo.PorVeiculo(grupo.getKey(),
                                ResumoDeCustos.consolidar(grupo.getValue(), despesas)))
                        .sorted(Comparator.comparing((ResumoDoPeriodo.PorVeiculo item) -> item.resumo().total()).reversed())
                        .toList(),
                porMotorista.entrySet().stream()
                        .map(grupo -> new ResumoDoPeriodo.PorMotorista(grupo.getKey(),
                                ResumoDeCustos.consolidar(grupo.getValue(), despesas)))
                        .sorted(Comparator.comparing((ResumoDoPeriodo.PorMotorista item) -> item.resumo().viagens()).reversed())
                        .toList(),
                porDia.entrySet().stream()
                        .map(grupo -> new ResumoDoPeriodo.PorDia(grupo.getKey(),
                                ResumoDeCustos.consolidar(grupo.getValue(), despesas)))
                        .toList());
    }

    private boolean saiuEntre(Viagem viagem, LocalDate de, LocalDate ate) {
        LocalDate dia = diaDaSaida(viagem);
        return !dia.isBefore(de) && !dia.isAfter(ate);
    }

    private LocalDate diaDaSaida(Viagem viagem) {
        return viagem.saida().atZone(fuso).toLocalDate();
    }

    private static Map<UUID, List<Viagem>> agrupar(List<Viagem> viagens, Function<Viagem, UUID> chave) {
        return viagens.stream().collect(Collectors.groupingBy(chave));
    }
}
