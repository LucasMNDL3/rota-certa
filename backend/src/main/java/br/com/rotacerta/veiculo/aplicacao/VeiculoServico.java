package br.com.rotacerta.veiculo.aplicacao;

import br.com.rotacerta.compartilhado.excecao.ConflitoException;
import br.com.rotacerta.compartilhado.excecao.RecursoNaoEncontradoException;
import br.com.rotacerta.veiculo.aplicacao.porta.VeiculoRepositorio;
import br.com.rotacerta.veiculo.dominio.DadosVeiculo;
import br.com.rotacerta.veiculo.dominio.MotivoIndisponibilidade;
import br.com.rotacerta.veiculo.dominio.Veiculo;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Casos de uso de veículos (RF02). */
@Service
public class VeiculoServico {

    private static final UUID NENHUM = new UUID(0, 0);

    private final VeiculoRepositorio repositorio;
    private final Clock relogio;

    public VeiculoServico(VeiculoRepositorio repositorio, Clock relogio) {
        this.repositorio = repositorio;
        this.relogio = relogio;
    }

    @Transactional
    public Veiculo cadastrar(DadosVeiculo dados) {
        Veiculo veiculo = Veiculo.cadastrar(dados, relogio.instant());
        garantirPrefixoLivre(veiculo.prefixo(), NENHUM);
        return repositorio.salvar(veiculo);
    }

    @Transactional
    public Veiculo atualizar(UUID veiculoId, DadosVeiculo dados) {
        Veiculo veiculo = buscar(veiculoId);
        veiculo.atualizar(dados);
        garantirPrefixoLivre(veiculo.prefixo(), veiculo.id());
        return repositorio.salvar(veiculo);
    }

    @Transactional
    public void desativar(UUID veiculoId) {
        Veiculo veiculo = buscar(veiculoId);
        veiculo.desativar();
        repositorio.salvar(veiculo);
    }

    @Transactional
    public Veiculo reativar(UUID veiculoId) {
        Veiculo veiculo = buscar(veiculoId);
        veiculo.reativar();
        return repositorio.salvar(veiculo);
    }

    /**
     * Marca o veículo como em uso fora da agenda ou em manutenção (RN30), ou o libera quando {@code motivo} é nulo.
     *
     * @param previsao quando deve voltar a ficar disponível; {@code null} = até ser liberado
     */
    @Transactional
    public Veiculo alterarSituacao(UUID veiculoId, MotivoIndisponibilidade motivo, Instant previsao) {
        Veiculo veiculo = buscar(veiculoId);
        if (motivo == null) {
            veiculo.liberar();
        } else {
            veiculo.marcarIndisponivel(motivo, relogio.instant(), previsao);
        }
        return repositorio.salvar(veiculo);
    }

    @Transactional(readOnly = true)
    public Veiculo buscar(UUID veiculoId) {
        return repositorio.buscar(veiculoId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Veículo"));
    }

    @Transactional(readOnly = true)
    public List<Veiculo> listar(boolean incluirInativos) {
        return repositorio.listar(incluirInativos);
    }

    /** Dois veículos não podem ter o mesmo prefixo (RN02). */
    private void garantirPrefixoLivre(String prefixo, UUID ignorarId) {
        if (repositorio.existePrefixo(prefixo, ignorarId)) {
            throw new ConflitoException("Já existe um veículo com o prefixo " + prefixo + ".");
        }
    }
}
