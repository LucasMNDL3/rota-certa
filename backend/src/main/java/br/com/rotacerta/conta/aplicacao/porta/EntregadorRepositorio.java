package br.com.rotacerta.conta.aplicacao.porta;

import br.com.rotacerta.conta.dominio.Entregador;
import java.util.Optional;
import java.util.UUID;

/** Porta de saída para persistir entregadores. */
public interface EntregadorRepositorio {

    Entregador salvar(Entregador entregador);

    Optional<Entregador> buscarPorId(UUID id);

    /** @param email já normalizado em minúsculas */
    Optional<Entregador> buscarPorEmail(String email);

    /** @param email já normalizado em minúsculas */
    boolean existeComEmail(String email);
}
