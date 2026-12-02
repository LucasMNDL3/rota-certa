package br.com.rotacerta.corrida.adaptador.persistencia;

import br.com.rotacerta.corrida.aplicacao.porta.CorridaRepositorio;
import br.com.rotacerta.corrida.dominio.Corrida;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Repository;

@Repository
class CorridaRepositorioJpa implements CorridaRepositorio {

    private final CorridaJpaRepository jpa;

    CorridaRepositorioJpa(CorridaJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public Corrida salvar(Corrida corrida) {
        return jpa.save(CorridaEntity.de(corrida)).paraDominio();
    }

    @Override
    public Optional<Corrida> buscar(UUID id, UUID entregadorId) {
        return jpa.findByIdAndEntregadorId(id, entregadorId).map(CorridaEntity::paraDominio);
    }

    @Override
    public List<Corrida> listarPorJornada(UUID jornadaId, UUID entregadorId) {
        return jpa.findByJornadaIdAndEntregadorIdOrderByRegistradaEmAsc(jornadaId, entregadorId).stream()
                .map(CorridaEntity::paraDominio)
                .toList();
    }

    @Override
    public List<Corrida> listarPorJornadas(Collection<UUID> jornadaIds, UUID entregadorId) {
        if (jornadaIds.isEmpty()) {
            return List.of();
        }
        return jpa.findByJornadaIdInAndEntregadorId(jornadaIds, entregadorId).stream()
                .map(CorridaEntity::paraDominio)
                .toList();
    }

    @Override
    public void excluir(Corrida corrida) {
        jpa.deleteById(corrida.id());
    }
}
