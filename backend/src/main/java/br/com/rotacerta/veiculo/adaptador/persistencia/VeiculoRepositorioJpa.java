package br.com.rotacerta.veiculo.adaptador.persistencia;

import br.com.rotacerta.veiculo.aplicacao.porta.VeiculoRepositorio;
import br.com.rotacerta.veiculo.dominio.Veiculo;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Repository;

@Repository
class VeiculoRepositorioJpa implements VeiculoRepositorio {

    private final VeiculoJpaRepository jpa;

    VeiculoRepositorioJpa(VeiculoJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public Veiculo salvar(Veiculo veiculo) {
        return jpa.save(VeiculoEntity.de(veiculo)).paraDominio();
    }

    @Override
    public Optional<Veiculo> buscar(UUID id, UUID entregadorId) {
        return jpa.findByIdAndEntregadorId(id, entregadorId).map(VeiculoEntity::paraDominio);
    }

    @Override
    public List<Veiculo> listar(UUID entregadorId, boolean incluirInativos) {
        List<VeiculoEntity> encontrados = incluirInativos
                ? jpa.findByEntregadorIdOrderByApelidoAsc(entregadorId)
                : jpa.findByEntregadorIdAndAtivoTrueOrderByApelidoAsc(entregadorId);
        return encontrados.stream().map(VeiculoEntity::paraDominio).toList();
    }
}
