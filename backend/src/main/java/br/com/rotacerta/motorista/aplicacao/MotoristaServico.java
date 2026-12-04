package br.com.rotacerta.motorista.aplicacao;

import br.com.rotacerta.compartilhado.excecao.RecursoNaoEncontradoException;
import br.com.rotacerta.motorista.aplicacao.porta.MotoristaRepositorio;
import br.com.rotacerta.motorista.aplicacao.porta.ViagensDoMotorista;
import br.com.rotacerta.motorista.aplicacao.porta.ViagensDoMotorista.UsoDeVeiculo;
import br.com.rotacerta.motorista.dominio.DadosMotorista;
import br.com.rotacerta.motorista.dominio.Motorista;
import br.com.rotacerta.veiculo.aplicacao.VeiculoServico;
import br.com.rotacerta.veiculo.dominio.Veiculo;
import java.time.Clock;
import java.time.Duration;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.BinaryOperator;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Casos de uso de motoristas (RF03, RF20). */
@Service
public class MotoristaServico {

    /** Janela usada para descobrir o veículo que cada motorista mais usa (RN33). */
    static final Duration JANELA_VEICULO_MAIS_USADO = Duration.ofDays(90);

    private static final Comparator<UsoDeVeiculo> MAIS_USADO = Comparator
            .comparingLong(UsoDeVeiculo::viagens)
            .thenComparing(UsoDeVeiculo::ultimaSaida);

    private final MotoristaRepositorio repositorio;
    private final VeiculoServico veiculoServico;
    private final ViagensDoMotorista viagensDoMotorista;
    private final Clock relogio;

    public MotoristaServico(MotoristaRepositorio repositorio, VeiculoServico veiculoServico,
                            ViagensDoMotorista viagensDoMotorista, Clock relogio) {
        this.repositorio = repositorio;
        this.veiculoServico = veiculoServico;
        this.viagensDoMotorista = viagensDoMotorista;
        this.relogio = relogio;
    }

    @Transactional
    public Motorista cadastrar(DadosMotorista dados) {
        return repositorio.salvar(Motorista.cadastrar(dados, relogio.instant()));
    }

    @Transactional
    public Motorista atualizar(UUID motoristaId, DadosMotorista dados) {
        Motorista motorista = buscar(motoristaId);
        motorista.atualizar(dados);
        return repositorio.salvar(motorista);
    }

    @Transactional
    public void desativar(UUID motoristaId) {
        Motorista motorista = buscar(motoristaId);
        motorista.desativar();
        repositorio.salvar(motorista);
    }

    @Transactional
    public Motorista reativar(UUID motoristaId) {
        Motorista motorista = buscar(motoristaId);
        motorista.reativar();
        return repositorio.salvar(motorista);
    }

    /**
     * Define o veículo que o motorista costuma usar, sugerido ao agendar (RN33); {@code null} tira a preferência.
     * O veículo precisa estar ativo.
     */
    @Transactional
    public Motorista definirVeiculoPreferido(UUID motoristaId, UUID veiculoId) {
        Motorista motorista = buscar(motoristaId);
        if (veiculoId != null) {
            veiculoServico.buscar(veiculoId).garantirAtivo();
        }
        motorista.preferirVeiculo(veiculoId);
        return repositorio.salvar(motorista);
    }

    /**
     * Para cada motorista, o veículo ativo com mais viagens não canceladas nos últimos 90 dias (RN33).
     * Empate: o da viagem mais recente. Motorista sem viagens no período não aparece no mapa.
     */
    @Transactional(readOnly = true)
    public Map<UUID, UUID> veiculosMaisUsados() {
        Set<UUID> ativos = veiculoServico.listar(false).stream().map(Veiculo::id).collect(Collectors.toSet());
        return viagensDoMotorista.usoDeVeiculosDesde(relogio.instant().minus(JANELA_VEICULO_MAIS_USADO)).stream()
                .filter(uso -> ativos.contains(uso.veiculoId()))
                .collect(Collectors.toMap(UsoDeVeiculo::motoristaId, uso -> uso,
                        BinaryOperator.maxBy(MAIS_USADO)))
                .entrySet().stream()
                .collect(Collectors.toMap(Map.Entry::getKey, entrada -> entrada.getValue().veiculoId()));
    }

    @Transactional(readOnly = true)
    public Motorista buscar(UUID motoristaId) {
        return repositorio.buscar(motoristaId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Motorista"));
    }

    @Transactional(readOnly = true)
    public List<Motorista> listar(boolean incluirInativos) {
        return repositorio.listar(incluirInativos);
    }
}
