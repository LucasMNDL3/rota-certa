package br.com.rotacerta.passageiro.adaptador.persistencia;

import br.com.rotacerta.passageiro.aplicacao.porta.PassageiroRepositorio;
import br.com.rotacerta.passageiro.dominio.Passageiro;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Repository;

@Repository
class PassageiroRepositorioJpa implements PassageiroRepositorio {

    private final PassageiroJpaRepository jpa;

    PassageiroRepositorioJpa(PassageiroJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public Passageiro salvar(Passageiro passageiro) {
        return jpa.saveAndFlush(PassageiroEntity.de(passageiro)).paraDominio();
    }

    @Override
    public Optional<Passageiro> buscar(UUID id) {
        return jpa.findById(id).map(PassageiroEntity::paraDominio);
    }

    @Override
    public List<Passageiro> buscarVarios(Collection<UUID> ids) {
        return jpa.findAllById(ids).stream().map(PassageiroEntity::paraDominio).toList();
    }

    @Override
    public List<Passageiro> listar(boolean incluirInativos) {
        List<PassageiroEntity> encontrados = incluirInativos
                ? jpa.findAllByOrderByNomeAsc()
                : jpa.findByAtivoTrueOrderByNomeAsc();
        return encontrados.stream().map(PassageiroEntity::paraDominio).toList();
    }

    @Override
    public boolean existeDocumento(String documento, UUID ignorarId) {
        return jpa.existsByDocumentoAndIdNot(documento, ignorarId);
    }
}
