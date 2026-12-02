package br.com.rotacerta.conta.adaptador.persistencia;

import br.com.rotacerta.conta.aplicacao.porta.EntregadorRepositorio;
import br.com.rotacerta.conta.dominio.Entregador;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Repository;

/** Adaptador da porta {@link EntregadorRepositorio} com Spring Data JPA. */
@Repository
class EntregadorRepositorioJpa implements EntregadorRepositorio {

    private final EntregadorJpaRepository jpa;

    EntregadorRepositorioJpa(EntregadorJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public Entregador salvar(Entregador entregador) {
        return jpa.save(EntregadorEntity.de(entregador)).paraDominio();
    }

    @Override
    public Optional<Entregador> buscarPorId(UUID id) {
        return jpa.findById(id).map(EntregadorEntity::paraDominio);
    }

    @Override
    public Optional<Entregador> buscarPorEmail(String email) {
        return jpa.findByEmail(email).map(EntregadorEntity::paraDominio);
    }

    @Override
    public boolean existeComEmail(String email) {
        return jpa.existsByEmail(email);
    }
}
