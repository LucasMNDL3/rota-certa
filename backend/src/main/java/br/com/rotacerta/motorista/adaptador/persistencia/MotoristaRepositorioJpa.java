package br.com.rotacerta.motorista.adaptador.persistencia;

import br.com.rotacerta.motorista.aplicacao.porta.MotoristaRepositorio;
import br.com.rotacerta.motorista.dominio.Motorista;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Repository;

@Repository
class MotoristaRepositorioJpa implements MotoristaRepositorio {

    private final MotoristaJpaRepository jpa;

    MotoristaRepositorioJpa(MotoristaJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public Motorista salvar(Motorista motorista) {
        return jpa.save(MotoristaEntity.de(motorista)).paraDominio();
    }

    @Override
    public Optional<Motorista> buscar(UUID id) {
        return jpa.findById(id).map(MotoristaEntity::paraDominio);
    }

    @Override
    public List<Motorista> listar(boolean incluirInativos) {
        List<MotoristaEntity> encontrados = incluirInativos
                ? jpa.findAllByOrderByNomeAsc()
                : jpa.findByAtivoTrueOrderByNomeAsc();
        return encontrados.stream().map(MotoristaEntity::paraDominio).toList();
    }
}
