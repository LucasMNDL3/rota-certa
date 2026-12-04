package br.com.rotacerta.passageiro.aplicacao.porta;

import br.com.rotacerta.passageiro.dominio.Passageiro;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Porta de saída para persistir passageiros. */
public interface PassageiroRepositorio {

    Passageiro salvar(Passageiro passageiro);

    Optional<Passageiro> buscar(UUID id);

    List<Passageiro> buscarVarios(Collection<UUID> ids);

    /** Ordenados pelo nome. */
    List<Passageiro> listar(boolean incluirInativos);

    /** @param documento já normalizado; {@code ignorarId} é o próprio passageiro, numa edição */
    boolean existeDocumento(String documento, UUID ignorarId);
}
