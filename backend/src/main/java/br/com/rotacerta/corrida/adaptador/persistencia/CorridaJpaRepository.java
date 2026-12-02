package br.com.rotacerta.corrida.adaptador.persistencia;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

interface CorridaJpaRepository extends JpaRepository<CorridaEntity, UUID> {

    Optional<CorridaEntity> findByIdAndEntregadorId(UUID id, UUID entregadorId);

    List<CorridaEntity> findByJornadaIdAndEntregadorIdOrderByRegistradaEmAsc(UUID jornadaId, UUID entregadorId);

    List<CorridaEntity> findByJornadaIdInAndEntregadorId(Collection<UUID> jornadaIds, UUID entregadorId);
}
