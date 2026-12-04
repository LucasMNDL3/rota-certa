package br.com.rotacerta.motorista.aplicacao.porta;

import br.com.rotacerta.motorista.dominio.Afastamento;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Porta de saída para persistir afastamentos. */
public interface AfastamentoRepositorio {

    Afastamento salvar(Afastamento afastamento);

    Optional<Afastamento> buscar(UUID id);

    void excluir(Afastamento afastamento);

    /** Mais recentes primeiro. */
    List<Afastamento> listarDoMotorista(UUID motoristaId);

    /** Afastamentos de qualquer motorista com algum dia entre {@code de} e {@code ate}, inclusive. */
    List<Afastamento> listarQueCruzam(LocalDate de, LocalDate ate);

    /** Afastamentos do motorista com algum dia entre {@code de} e {@code ate}, inclusive. */
    List<Afastamento> listarDoMotoristaQueCruzam(UUID motoristaId, LocalDate de, LocalDate ate);
}
