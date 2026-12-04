package br.com.rotacerta.conta.adaptador.persistencia;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

interface AdministradorJpaRepository extends JpaRepository<AdministradorEntity, UUID> {

    Optional<AdministradorEntity> findByEmail(String email);

    @Modifying
    @Query("delete from AdministradorEntity a where a.id <> :id")
    void excluirTodosExceto(@Param("id") UUID id);
}
