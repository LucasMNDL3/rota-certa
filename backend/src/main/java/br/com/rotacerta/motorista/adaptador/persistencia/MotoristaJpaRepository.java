package br.com.rotacerta.motorista.adaptador.persistencia;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

interface MotoristaJpaRepository extends JpaRepository<MotoristaEntity, UUID> {

    List<MotoristaEntity> findAllByOrderByNomeAsc();

    List<MotoristaEntity> findByAtivoTrueOrderByNomeAsc();
}
