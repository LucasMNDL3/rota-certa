package br.com.rotacerta.viagem.aplicacao;

import br.com.rotacerta.motorista.aplicacao.MotoristaServico;
import br.com.rotacerta.motorista.dominio.Motorista;
import br.com.rotacerta.passageiro.aplicacao.PassageiroServico;
import br.com.rotacerta.passageiro.dominio.Passageiro;
import br.com.rotacerta.veiculo.aplicacao.VeiculoServico;
import br.com.rotacerta.veiculo.dominio.Veiculo;
import br.com.rotacerta.viagem.dominio.CustosDaViagem;
import br.com.rotacerta.viagem.dominio.Despesa;
import br.com.rotacerta.viagem.dominio.Viagem;
import java.time.Clock;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Monta a visão completa das viagens para a API, buscando os cadastros relacionados em lote
 * (uma consulta por tipo de cadastro, e não uma por viagem).
 */
@Service
public class ConsultaDeViagens {

    private final VeiculoServico veiculoServico;
    private final MotoristaServico motoristaServico;
    private final PassageiroServico passageiroServico;
    private final DespesaServico despesaServico;
    private final Clock relogio;

    public ConsultaDeViagens(VeiculoServico veiculoServico, MotoristaServico motoristaServico,
                             PassageiroServico passageiroServico, DespesaServico despesaServico, Clock relogio) {
        this.veiculoServico = veiculoServico;
        this.motoristaServico = motoristaServico;
        this.passageiroServico = passageiroServico;
        this.despesaServico = despesaServico;
        this.relogio = relogio;
    }

    @Transactional(readOnly = true)
    public ViagemDetalhada detalhar(Viagem viagem) {
        return detalhar(List.of(viagem)).get(0);
    }

    /** Detalha uma viagem que ainda não foi salva (simulação): ela não tem despesas. */
    @Transactional(readOnly = true)
    public ViagemDetalhada detalharSimulacao(Viagem viagem) {
        return detalhar(List.of(viagem), false).get(0);
    }

    @Transactional(readOnly = true)
    public List<ViagemDetalhada> detalhar(List<Viagem> viagens) {
        return detalhar(viagens, true);
    }

    private List<ViagemDetalhada> detalhar(List<Viagem> viagens, boolean buscarDespesas) {
        if (viagens.isEmpty()) {
            return List.of();
        }
        Map<UUID, Veiculo> veiculos = porId(veiculoServico.listar(true), Veiculo::id);
        Map<UUID, Motorista> motoristas = porId(motoristaServico.listar(true), Motorista::id);
        Set<UUID> idsPassageiros = viagens.stream()
                .flatMap(viagem -> viagem.passageiroIds().stream())
                .collect(Collectors.toSet());
        Map<UUID, Passageiro> passageiros = porId(passageiroServico.buscarVarios(idsPassageiros), Passageiro::id);
        Map<UUID, List<Despesa>> despesas = buscarDespesas
                ? despesaServico.listarDasViagens(viagens.stream().map(Viagem::id).toList()).stream()
                        .collect(Collectors.groupingBy(Despesa::viagemId))
                : Map.of();

        return viagens.stream().map(viagem -> {
            List<Despesa> despesasDaViagem = despesas.getOrDefault(viagem.id(), List.of());
            List<Passageiro> passageirosDaViagem = viagem.passageiroIds().stream()
                    .map(passageiros::get)
                    .sorted(Comparator.comparing(Passageiro::nome, String.CASE_INSENSITIVE_ORDER))
                    .toList();
            return new ViagemDetalhada(viagem, viagem.situacao(relogio.instant()), veiculos.get(viagem.veiculoId()),
                    motoristas.get(viagem.motoristaId()), passageirosDaViagem, despesasDaViagem,
                    CustosDaViagem.de(viagem, despesasDaViagem));
        }).toList();
    }

    private static <T> Map<UUID, T> porId(List<T> itens, Function<T, UUID> id) {
        return itens.stream().collect(Collectors.toMap(id, Function.identity()));
    }
}
