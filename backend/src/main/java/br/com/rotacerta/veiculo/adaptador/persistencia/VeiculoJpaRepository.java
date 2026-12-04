package br.com.rotacerta.veiculo.adaptador.persistencia;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

interface VeiculoJpaRepository extends JpaRepository<VeiculoEntity, UUID> {

    @EntityGraph(attributePaths = "consumos")
    List<VeiculoEntity> findAllByOrderByPrefixoAsc();

    @EntityGraph(attributePaths = "consumos")
    List<VeiculoEntity> findByAtivoTrueOrderByPrefixoAsc();

    boolean existsByPrefixoAndIdNot(String prefixo, UUID id);
}
