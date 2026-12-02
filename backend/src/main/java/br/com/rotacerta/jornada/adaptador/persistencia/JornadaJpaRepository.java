package br.com.rotacerta.jornada.adaptador.persistencia;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

interface JornadaJpaRepository extends JpaRepository<JornadaEntity, UUID> {

    Optional<JornadaEntity> findByIdAndEntregadorId(UUID id, UUID entregadorId);

    Optional<JornadaEntity> findByEntregadorIdAndData(UUID entregadorId, LocalDate data);

    List<JornadaEntity> findByEntregadorIdAndDataBetweenOrderByDataDesc(UUID entregadorId, LocalDate de, LocalDate ate);
}
