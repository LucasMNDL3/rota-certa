package br.com.rotacerta.jornada.adaptador.persistencia;

import br.com.rotacerta.jornada.aplicacao.porta.JornadaRepositorio;
import br.com.rotacerta.jornada.dominio.Jornada;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Repository;

@Repository
class JornadaRepositorioJpa implements JornadaRepositorio {

    private final JornadaJpaRepository jpa;

    JornadaRepositorioJpa(JornadaJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public Jornada salvar(Jornada jornada) {
        return jpa.save(JornadaEntity.de(jornada)).paraDominio();
    }

    @Override
    public Optional<Jornada> buscar(UUID id, UUID entregadorId) {
        return jpa.findByIdAndEntregadorId(id, entregadorId).map(JornadaEntity::paraDominio);
    }

    @Override
    public Optional<Jornada> buscarPorData(UUID entregadorId, LocalDate data) {
        return jpa.findByEntregadorIdAndData(entregadorId, data).map(JornadaEntity::paraDominio);
    }

    @Override
    public List<Jornada> listarPorPeriodo(UUID entregadorId, LocalDate de, LocalDate ate) {
        return jpa.findByEntregadorIdAndDataBetweenOrderByDataDesc(entregadorId, de, ate).stream()
                .map(JornadaEntity::paraDominio)
                .toList();
    }

    @Override
    public void excluir(Jornada jornada) {
        jpa.deleteById(jornada.id());
    }
}
