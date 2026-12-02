package br.com.rotacerta.veiculo.aplicacao.porta;

import br.com.rotacerta.veiculo.dominio.Veiculo;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Porta de saída para persistir veículos. Todas as consultas são filtradas pelo dono (RN02). */
public interface VeiculoRepositorio {

    Veiculo salvar(Veiculo veiculo);

    Optional<Veiculo> buscar(UUID id, UUID entregadorId);

    List<Veiculo> listar(UUID entregadorId, boolean incluirInativos);
}
