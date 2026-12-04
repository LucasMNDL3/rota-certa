package br.com.rotacerta.motorista.aplicacao.porta;

import br.com.rotacerta.motorista.dominio.Motorista;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Porta de saída para persistir motoristas. */
public interface MotoristaRepositorio {

    Motorista salvar(Motorista motorista);

    Optional<Motorista> buscar(UUID id);

    /** Ordenados pelo nome. */
    List<Motorista> listar(boolean incluirInativos);
}
