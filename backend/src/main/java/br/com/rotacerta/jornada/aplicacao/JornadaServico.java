package br.com.rotacerta.jornada.aplicacao;

import br.com.rotacerta.compartilhado.excecao.ConflitoException;
import br.com.rotacerta.compartilhado.excecao.RecursoNaoEncontradoException;
import br.com.rotacerta.jornada.aplicacao.porta.JornadaRepositorio;
import br.com.rotacerta.jornada.dominio.DadosJornada;
import br.com.rotacerta.jornada.dominio.Jornada;
import br.com.rotacerta.veiculo.aplicacao.VeiculoServico;
import br.com.rotacerta.veiculo.dominio.Veiculo;
import java.time.Clock;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Casos de uso de jornadas (RF05, RF06, RF15). */
@Service
public class JornadaServico {

    private static final DateTimeFormatter FORMATO_DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final JornadaRepositorio repositorio;
    private final VeiculoServico veiculoServico;
    private final Clock relogio;

    public JornadaServico(JornadaRepositorio repositorio, VeiculoServico veiculoServico, Clock relogio) {
        this.repositorio = repositorio;
        this.veiculoServico = veiculoServico;
        this.relogio = relogio;
    }

    @Transactional
    public Jornada abrir(UUID entregadorId, DadosJornada dados) {
        garantirDataLivre(entregadorId, dados.data(), null);
        validarVeiculoPadrao(entregadorId, dados);
        return repositorio.salvar(Jornada.abrir(entregadorId, dados, relogio.instant()));
    }

    @Transactional
    public Jornada atualizar(UUID entregadorId, UUID jornadaId, DadosJornada dados) {
        Jornada jornada = buscar(entregadorId, jornadaId);
        garantirDataLivre(entregadorId, dados.data(), jornadaId);
        validarVeiculoPadrao(entregadorId, dados);
        jornada.atualizar(dados);
        return repositorio.salvar(jornada);
    }

    @Transactional
    public void excluir(UUID entregadorId, UUID jornadaId) {
        repositorio.excluir(buscar(entregadorId, jornadaId));
    }

    @Transactional(readOnly = true)
    public Jornada buscar(UUID entregadorId, UUID jornadaId) {
        return repositorio.buscar(jornadaId, entregadorId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Jornada"));
    }

    @Transactional(readOnly = true)
    public List<Jornada> listar(UUID entregadorId, LocalDate de, LocalDate ate) {
        return repositorio.listarPorPeriodo(entregadorId, de, ate);
    }

    /** Uma jornada por data (RN03). O banco também garante com uma constraint unique. */
    private void garantirDataLivre(UUID entregadorId, LocalDate data, UUID jornadaAtualId) {
        if (data == null) {
            return; // o domínio acusa o campo obrigatório
        }
        repositorio.buscarPorData(entregadorId, data)
                .filter(existente -> !existente.id().equals(jornadaAtualId))
                .ifPresent(existente -> {
                    throw new ConflitoException("Já existe uma jornada em " + data.format(FORMATO_DATA) + ".");
                });
    }

    /** O veículo padrão precisa ser do entregador, estar ativo e aceitar o combustível do dia. */
    private void validarVeiculoPadrao(UUID entregadorId, DadosJornada dados) {
        if (dados.veiculoPadraoId() == null) {
            return;
        }
        Veiculo veiculo = veiculoServico.buscar(entregadorId, dados.veiculoPadraoId());
        veiculo.garantirAtivo();
        if (dados.combustivel() != null) {
            veiculo.consumoPara(dados.combustivel());
        }
    }
}
