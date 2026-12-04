package br.com.rotacerta.passageiro.adaptador.persistencia;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

interface PassageiroJpaRepository extends JpaRepository<PassageiroEntity, UUID> {

    List<PassageiroEntity> findAllByOrderByNomeAsc();

    List<PassageiroEntity> findByAtivoTrueOrderByNomeAsc();

    boolean existsByDocumentoAndIdNot(String documento, UUID id);
}
