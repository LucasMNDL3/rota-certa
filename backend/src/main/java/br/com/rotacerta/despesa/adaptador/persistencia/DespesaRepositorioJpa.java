package br.com.rotacerta.despesa.adaptador.persistencia;

import br.com.rotacerta.despesa.aplicacao.porta.DespesaRepositorio;
import br.com.rotacerta.despesa.dominio.Despesa;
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
    public Optional<Despesa> buscar(UUID id, UUID entregadorId) {
        return jpa.findByIdAndEntregadorId(id, entregadorId).map(DespesaEntity::paraDominio);
    }

    @Override
    public List<Despesa> listarPorJornada(UUID jornadaId, UUID entregadorId) {
        return jpa.findByJornadaIdAndEntregadorIdOrderByRegistradaEmAsc(jornadaId, entregadorId).stream()
                .map(DespesaEntity::paraDominio)
                .toList();
    }

    @Override
    public List<Despesa> listarPorJornadas(Collection<UUID> jornadaIds, UUID entregadorId) {
        if (jornadaIds.isEmpty()) {
            return List.of();
        }
        return jpa.findByJornadaIdInAndEntregadorId(jornadaIds, entregadorId).stream()
                .map(DespesaEntity::paraDominio)
                .toList();
    }

    @Override
    public void excluir(Despesa despesa) {
        jpa.deleteById(despesa.id());
    }
}
