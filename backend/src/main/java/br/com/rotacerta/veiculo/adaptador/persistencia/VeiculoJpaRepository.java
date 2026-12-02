package br.com.rotacerta.veiculo.adaptador.persistencia;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

interface VeiculoJpaRepository extends JpaRepository<VeiculoEntity, UUID> {

    Optional<VeiculoEntity> findByIdAndEntregadorId(UUID id, UUID entregadorId);

    @EntityGraph(attributePaths = "consumos")
    List<VeiculoEntity> findByEntregadorIdOrderByApelidoAsc(UUID entregadorId);

    @EntityGraph(attributePaths = "consumos")
    List<VeiculoEntity> findByEntregadorIdAndAtivoTrueOrderByApelidoAsc(UUID entregadorId);
}
