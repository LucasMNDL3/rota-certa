package br.com.rotacerta.viagem.adaptador.persistencia;

import br.com.rotacerta.viagem.aplicacao.porta.DespesaRepositorio;
import br.com.rotacerta.viagem.dominio.Despesa;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Repository;

@Repository
class DespesaRepositorioJpa implements DespesaRepositorio {

    private final DespesaJpaRepository jpa;

    DespesaRepositorioJpa(DespesaJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public Despesa salvar(Despesa despesa) {
        return jpa.save(DespesaEntity.de(despesa)).paraDominio();
    }

    @Override
    public Optional<Despesa> buscar(UUID id) {
        return jpa.findById(id).map(DespesaEntity::paraDominio);
    }

    @Override
    public void excluir(Despesa despesa) {
        jpa.deleteById(despesa.id());
    }

    @Override
    public List<Despesa> listarDaViagem(UUID viagemId) {
        return jpa.findByViagemIdOrderByRegistradaEmAsc(viagemId).stream().map(DespesaEntity::paraDominio).toList();
    }

    @Override
    public List<Despesa> listarDasViagens(Collection<UUID> viagemIds) {
        return jpa.findByViagemIdInOrderByRegistradaEmAsc(viagemIds).stream().map(DespesaEntity::paraDominio).toList();
    }
}
