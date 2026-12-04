package br.com.rotacerta.conta.aplicacao.porta;

import br.com.rotacerta.conta.dominio.Administrador;
import java.util.Optional;
import java.util.UUID;

/** Porta de saída para persistir o administrador. */
public interface AdministradorRepositorio {

    Administrador salvar(Administrador administrador);

    Optional<Administrador> buscarPorId(UUID id);

    /** @param email já normalizado em minúsculas */
    Optional<Administrador> buscarPorEmail(String email);

    /** Remove qualquer outro administrador: o sistema tem um só (RN01). */
    void excluirTodosExceto(UUID id);
}
