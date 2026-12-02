package br.com.rotacerta.conta.adaptador.persistencia;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

interface EntregadorJpaRepository extends JpaRepository<EntregadorEntity, UUID> {

    Optional<EntregadorEntity> findByEmail(String email);

    boolean existsByEmail(String email);
}
