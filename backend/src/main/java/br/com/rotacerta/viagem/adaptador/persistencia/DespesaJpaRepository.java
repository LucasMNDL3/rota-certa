package br.com.rotacerta.viagem.adaptador.persistencia;

import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

interface DespesaJpaRepository extends JpaRepository<DespesaEntity, UUID> {

    List<DespesaEntity> findByViagemIdOrderByRegistradaEmAsc(UUID viagemId);

    List<DespesaEntity> findByViagemIdInOrderByRegistradaEmAsc(Collection<UUID> viagemIds);
}
