package br.com.rotacerta.despesa.aplicacao;

import br.com.rotacerta.compartilhado.excecao.RecursoNaoEncontradoException;
import br.com.rotacerta.despesa.aplicacao.porta.DespesaRepositorio;
import br.com.rotacerta.despesa.dominio.DadosDespesa;
import br.com.rotacerta.despesa.dominio.Despesa;
import br.com.rotacerta.jornada.aplicacao.JornadaServico;
import br.com.rotacerta.jornada.dominio.Jornada;
import java.time.Clock;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Casos de uso de despesas (RF11, RF15). */
@Service
public class DespesaServico {

    private final DespesaRepositorio repositorio;
    private final JornadaServico jornadaServico;
    private final Clock relogio;

    public DespesaServico(DespesaRepositorio repositorio, JornadaServico jornadaServico, Clock relogio) {
        this.repositorio = repositorio;
        this.jornadaServico = jornadaServico;
        this.relogio = relogio;
    }

    @Transactional
    public Despesa registrar(UUID entregadorId, UUID jornadaId, DadosDespesa dados) {
        Jornada jornada = jornadaServico.buscar(entregadorId, jornadaId);
        return repositorio.salvar(Despesa.registrar(entregadorId, jornada.id(), dados, relogio.instant()));
    }

    @Transactional
    public Despesa atualizar(UUID entregadorId, UUID jornadaId, UUID despesaId, DadosDespesa dados) {
        Despesa despesa = buscar(entregadorId, jornadaId, despesaId);
        despesa.atualizar(dados);
        return repositorio.salvar(despesa);
    }

    @Transactional
    public void excluir(UUID entregadorId, UUID jornadaId, UUID despesaId) {
        repositorio.excluir(buscar(entregadorId, jornadaId, despesaId));
    }

    @Transactional(readOnly = true)
    public List<Despesa> listarDaJornada(UUID entregadorId, UUID jornadaId) {
        jornadaServico.buscar(entregadorId, jornadaId); // 404 se a jornada não for do entregador
        return repositorio.listarPorJornada(jornadaId, entregadorId);
    }

    @Transactional(readOnly = true)
    public List<Despesa> listarDasJornadas(UUID entregadorId, Collection<UUID> jornadaIds) {
        return jornadaIds.isEmpty() ? List.of() : repositorio.listarPorJornadas(jornadaIds, entregadorId);
    }

    private Despesa buscar(UUID entregadorId, UUID jornadaId, UUID despesaId) {
        return repositorio.buscar(despesaId, entregadorId)
                .filter(despesa -> despesa.jornadaId().equals(jornadaId))
                .orElseThrow(() -> new RecursoNaoEncontradoException("Despesa"));
    }
}
