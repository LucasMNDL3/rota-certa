package br.com.rotacerta.corrida.aplicacao.porta;

import br.com.rotacerta.corrida.dominio.Corrida;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Porta de saída para persistir corridas. Todas as consultas são filtradas pelo dono (RN02). */
public interface CorridaRepositorio {

    Corrida salvar(Corrida corrida);

    Optional<Corrida> buscar(UUID id, UUID entregadorId);

    /** Corridas da jornada, da mais antiga para a mais recente. */
    List<Corrida> listarPorJornada(UUID jornadaId, UUID entregadorId);

    List<Corrida> listarPorJornadas(Collection<UUID> jornadaIds, UUID entregadorId);

    void excluir(Corrida corrida);
}
