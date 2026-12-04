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
        return jpa.saveAndFlush(VeiculoEntity.de(veiculo)).paraDominio();
    }

    @Override
    public Optional<Veiculo> buscar(UUID id) {
        return jpa.findById(id).map(VeiculoEntity::paraDominio);
    }

    @Override
    public List<Veiculo> listar(boolean incluirInativos) {
        List<VeiculoEntity> encontrados = incluirInativos
                ? jpa.findAllByOrderByPrefixoAsc()
                : jpa.findByAtivoTrueOrderByPrefixoAsc();
        return encontrados.stream().map(VeiculoEntity::paraDominio).toList();
    }

    @Override
    public boolean existePrefixo(String prefixo, UUID ignorarId) {
        return jpa.existsByPrefixoAndIdNot(prefixo, ignorarId);
    }
}
