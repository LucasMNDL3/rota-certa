package br.com.rotacerta.viagem.aplicacao;

import br.com.rotacerta.compartilhado.excecao.RecursoNaoEncontradoException;
import br.com.rotacerta.viagem.aplicacao.porta.DespesaRepositorio;
import br.com.rotacerta.viagem.aplicacao.porta.ViagemRepositorio;
import br.com.rotacerta.viagem.dominio.DadosDespesa;
import br.com.rotacerta.viagem.dominio.Despesa;
import java.time.Clock;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Casos de uso de despesas da viagem (RF12). */
@Service
public class DespesaServico {

    private final DespesaRepositorio repositorio;
    private final ViagemRepositorio viagens;
    private final Clock relogio;

    public DespesaServico(DespesaRepositorio repositorio, ViagemRepositorio viagens, Clock relogio) {
        this.repositorio = repositorio;
        this.viagens = viagens;
        this.relogio = relogio;
    }

    /** Aceita despesa mesmo em viagem cancelada: um hotel pago antes do cancelamento continua sendo gasto. */
    @Transactional
    public Despesa registrar(UUID viagemId, DadosDespesa dados) {
        garantirViagem(viagemId);
        return repositorio.salvar(Despesa.registrar(viagemId, dados, relogio.instant()));
    }

    @Transactional
    public Despesa atualizar(UUID viagemId, UUID despesaId, DadosDespesa dados) {
        Despesa despesa = buscar(viagemId, despesaId);
        despesa.atualizar(dados);
        return repositorio.salvar(despesa);
    }

    @Transactional
    public void excluir(UUID viagemId, UUID despesaId) {
        repositorio.excluir(buscar(viagemId, despesaId));
    }

    @Transactional(readOnly = true)
    public List<Despesa> listarDaViagem(UUID viagemId) {
        garantirViagem(viagemId);
        return repositorio.listarDaViagem(viagemId);
    }

    @Transactional(readOnly = true)
    public List<Despesa> listarDasViagens(Collection<UUID> viagemIds) {
        return viagemIds.isEmpty() ? List.of() : repositorio.listarDasViagens(viagemIds);
    }

    private void garantirViagem(UUID viagemId) {
        if (viagens.buscar(viagemId).isEmpty()) {
            throw new RecursoNaoEncontradoException("Viagem");
        }
    }

    private Despesa buscar(UUID viagemId, UUID despesaId) {
        return repositorio.buscar(despesaId)
                .filter(despesa -> despesa.viagemId().equals(viagemId))
                .orElseThrow(() -> new RecursoNaoEncontradoException("Despesa"));
    }
}
