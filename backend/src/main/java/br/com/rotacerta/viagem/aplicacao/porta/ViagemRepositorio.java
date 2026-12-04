package br.com.rotacerta.viagem.aplicacao.porta;

import br.com.rotacerta.compartilhado.dominio.Periodo;
import br.com.rotacerta.viagem.dominio.Viagem;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Porta de saída para persistir viagens. */
public interface ViagemRepositorio {

    Viagem salvar(Viagem viagem);

    Optional<Viagem> buscar(UUID id);

    void excluir(Viagem viagem);

    /** Viagens com algum instante dentro do período, em ordem de saída. */
    List<Viagem> listarQueCruzam(Periodo periodo, boolean incluirCanceladas);

    /** Viagens não canceladas com algum instante dentro do período: as que ocupam a agenda. */
    List<Viagem> ativasQueCruzam(Periodo periodo);

    /** @param portaria já normalizada; {@code ignorarId} é a própria viagem, numa edição */
    boolean existePortaria(String portaria, UUID ignorarId);

    /** Maior portaria só com números (ex.: 75), canceladas incluídas; vazio se nenhuma for numérica. */
    Optional<Long> maiorPortariaNumerica();
}
