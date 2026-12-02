package br.com.rotacerta.despesa.aplicacao.porta;

import br.com.rotacerta.despesa.dominio.Despesa;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Porta de saída para persistir despesas. Todas as consultas são filtradas pelo dono (RN02). */
public interface DespesaRepositorio {

    Despesa salvar(Despesa despesa);

    Optional<Despesa> buscar(UUID id, UUID entregadorId);

    List<Despesa> listarPorJornada(UUID jornadaId, UUID entregadorId);

    List<Despesa> listarPorJornadas(Collection<UUID> jornadaIds, UUID entregadorId);

    void excluir(Despesa despesa);
}
