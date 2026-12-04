package br.com.rotacerta.conta.adaptador.persistencia;

import br.com.rotacerta.conta.aplicacao.porta.AdministradorRepositorio;
import br.com.rotacerta.conta.dominio.Administrador;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Repository;

/** Adaptador da porta {@link AdministradorRepositorio} com Spring Data JPA. */
@Repository
class AdministradorRepositorioJpa implements AdministradorRepositorio {

    private final AdministradorJpaRepository jpa;

    AdministradorRepositorioJpa(AdministradorJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public Administrador salvar(Administrador administrador) {
        return jpa.save(AdministradorEntity.de(administrador)).paraDominio();
    }

    @Override
    public Optional<Administrador> buscarPorId(UUID id) {
        return jpa.findById(id).map(AdministradorEntity::paraDominio);
    }

    @Override
    public Optional<Administrador> buscarPorEmail(String email) {
        return jpa.findByEmail(email).map(AdministradorEntity::paraDominio);
    }

    @Override
    public void excluirTodosExceto(UUID id) {
        jpa.excluirTodosExceto(id);
    }
}
