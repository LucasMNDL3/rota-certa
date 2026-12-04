package br.com.rotacerta.veiculo.aplicacao.porta;

import br.com.rotacerta.veiculo.dominio.Veiculo;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Porta de saída para persistir veículos. */
public interface VeiculoRepositorio {

    Veiculo salvar(Veiculo veiculo);

    Optional<Veiculo> buscar(UUID id);

    /** Ordenados pelo prefixo. */
    List<Veiculo> listar(boolean incluirInativos);

    /** @param prefixo já normalizado; {@code ignorarId} é o próprio veículo, numa edição */
    boolean existePrefixo(String prefixo, UUID ignorarId);
}
