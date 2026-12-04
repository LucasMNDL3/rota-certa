package br.com.rotacerta.viagem.aplicacao.porta;

import br.com.rotacerta.viagem.dominio.Despesa;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Porta de saída para persistir despesas de viagem. */
public interface DespesaRepositorio {

    Despesa salvar(Despesa despesa);

    Optional<Despesa> buscar(UUID id);

    void excluir(Despesa despesa);

    List<Despesa> listarDaViagem(UUID viagemId);

    List<Despesa> listarDasViagens(Collection<UUID> viagemIds);
}
