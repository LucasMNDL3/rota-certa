package br.com.rotacerta.viagem.adaptador.persistencia;

import br.com.rotacerta.compartilhado.dominio.Periodo;
import br.com.rotacerta.viagem.aplicacao.porta.ViagemRepositorio;
import br.com.rotacerta.viagem.dominio.Viagem;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Repository;

@Repository
class ViagemRepositorioJpa implements ViagemRepositorio {

    private final ViagemJpaRepository jpa;

    ViagemRepositorioJpa(ViagemJpaRepository jpa) {
        this.jpa = jpa;
    }

    /** {@code saveAndFlush}: uma violação das restrições de exclusão aparece aqui, dentro da transação. */
    @Override
    public Viagem salvar(Viagem viagem) {
        return jpa.saveAndFlush(ViagemEntity.de(viagem)).paraDominio();
    }

    @Override
    public Optional<Viagem> buscar(UUID id) {
        return jpa.findById(id).map(ViagemEntity::paraDominio);
    }

    @Override
    public void excluir(Viagem viagem) {
        jpa.deleteById(viagem.id());
    }

    @Override
    public List<Viagem> listarQueCruzam(Periodo periodo, boolean incluirCanceladas) {
        return jpa.queCruzam(periodo.inicio(), periodo.fim(), incluirCanceladas).stream()
                .map(ViagemEntity::paraDominio).toList();
    }

    @Override
    public List<Viagem> ativasQueCruzam(Periodo periodo) {
        return listarQueCruzam(periodo, false);
    }

    @Override
    public boolean existePortaria(String portaria, UUID ignorarId) {
        return jpa.existsByPortariaAndIdNot(portaria, ignorarId);
    }

    @Override
    public Optional<Long> maiorPortariaNumerica() {
        return Optional.ofNullable(jpa.maiorPortariaNumerica());
    }
}
