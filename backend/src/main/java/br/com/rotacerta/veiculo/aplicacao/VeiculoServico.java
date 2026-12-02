package br.com.rotacerta.veiculo.aplicacao;

import br.com.rotacerta.compartilhado.excecao.RecursoNaoEncontradoException;
import br.com.rotacerta.veiculo.aplicacao.porta.VeiculoRepositorio;
import br.com.rotacerta.veiculo.dominio.DadosVeiculo;
import br.com.rotacerta.veiculo.dominio.Veiculo;
import java.time.Clock;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Casos de uso de veículos (RF03, RF04). */
@Service
public class VeiculoServico {

    private final VeiculoRepositorio repositorio;
    private final Clock relogio;

    public VeiculoServico(VeiculoRepositorio repositorio, Clock relogio) {
        this.repositorio = repositorio;
        this.relogio = relogio;
    }

    @Transactional
    public Veiculo cadastrar(UUID entregadorId, DadosVeiculo dados) {
        return repositorio.salvar(Veiculo.cadastrar(entregadorId, dados, relogio.instant()));
    }

    @Transactional
    public Veiculo atualizar(UUID entregadorId, UUID veiculoId, DadosVeiculo dados) {
        Veiculo veiculo = buscar(entregadorId, veiculoId);
        veiculo.atualizar(dados);
        return repositorio.salvar(veiculo);
    }

    @Transactional
    public void desativar(UUID entregadorId, UUID veiculoId) {
        Veiculo veiculo = buscar(entregadorId, veiculoId);
        veiculo.desativar();
        repositorio.salvar(veiculo);
    }

    @Transactional
    public Veiculo reativar(UUID entregadorId, UUID veiculoId) {
        Veiculo veiculo = buscar(entregadorId, veiculoId);
        veiculo.reativar();
        return repositorio.salvar(veiculo);
    }

    @Transactional(readOnly = true)
    public Veiculo buscar(UUID entregadorId, UUID veiculoId) {
        return repositorio.buscar(veiculoId, entregadorId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Veículo"));
    }

    @Transactional(readOnly = true)
    public List<Veiculo> listar(UUID entregadorId, boolean incluirInativos) {
        return repositorio.listar(entregadorId, incluirInativos);
    }
}
