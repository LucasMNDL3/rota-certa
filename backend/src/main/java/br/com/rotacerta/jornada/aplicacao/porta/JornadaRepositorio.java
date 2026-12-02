package br.com.rotacerta.jornada.aplicacao.porta;

import br.com.rotacerta.jornada.dominio.Jornada;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Porta de saída para persistir jornadas. Todas as consultas são filtradas pelo dono (RN02). */
public interface JornadaRepositorio {

    Jornada salvar(Jornada jornada);

    Optional<Jornada> buscar(UUID id, UUID entregadorId);

    Optional<Jornada> buscarPorData(UUID entregadorId, LocalDate data);

    /** Jornadas entre as datas (inclusive), da mais recente para a mais antiga. */
    List<Jornada> listarPorPeriodo(UUID entregadorId, LocalDate de, LocalDate ate);

    /** Remove a jornada. O banco remove em cascata as corridas e despesas dela (RF15). */
    void excluir(Jornada jornada);
}
