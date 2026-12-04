package br.com.rotacerta.motorista.adaptador.persistencia;

import br.com.rotacerta.motorista.aplicacao.porta.AfastamentoRepositorio;
import br.com.rotacerta.motorista.dominio.Afastamento;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Repository;

@Repository
class AfastamentoRepositorioJpa implements AfastamentoRepositorio {

    private final AfastamentoJpaRepository jpa;

    AfastamentoRepositorioJpa(AfastamentoJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public Afastamento salvar(Afastamento afastamento) {
        return jpa.saveAndFlush(AfastamentoEntity.de(afastamento)).paraDominio();
    }

    @Override
    public Optional<Afastamento> buscar(UUID id) {
        return jpa.findById(id).map(AfastamentoEntity::paraDominio);
    }

    @Override
    public void excluir(Afastamento afastamento) {
        jpa.deleteById(afastamento.id());
    }

    @Override
    public List<Afastamento> listarDoMotorista(UUID motoristaId) {
        return jpa.findByMotoristaIdOrderByInicioDesc(motoristaId).stream()
                .map(AfastamentoEntity::paraDominio).toList();
    }

    @Override
    public List<Afastamento> listarQueCruzam(LocalDate de, LocalDate ate) {
        return jpa.findByInicioLessThanEqualAndFimGreaterThanEqualOrderByInicioAsc(ate, de).stream()
                .map(AfastamentoEntity::paraDominio).toList();
    }

    @Override
    public List<Afastamento> listarDoMotoristaQueCruzam(UUID motoristaId, LocalDate de, LocalDate ate) {
        return jpa.findByMotoristaIdAndInicioLessThanEqualAndFimGreaterThanEqualOrderByInicioAsc(motoristaId, ate, de)
                .stream().map(AfastamentoEntity::paraDominio).toList();
    }
}
