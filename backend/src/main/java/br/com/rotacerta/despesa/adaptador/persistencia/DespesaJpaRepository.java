package br.com.rotacerta.despesa.adaptador.persistencia;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

interface DespesaJpaRepository extends JpaRepository<DespesaEntity, UUID> {

    Optional<DespesaEntity> findByIdAndEntregadorId(UUID id, UUID entregadorId);

    List<DespesaEntity> findByJornadaIdAndEntregadorIdOrderByRegistradaEmAsc(UUID jornadaId, UUID entregadorId);

    List<DespesaEntity> findByJornadaIdInAndEntregadorId(Collection<UUID> jornadaIds, UUID entregadorId);
}
