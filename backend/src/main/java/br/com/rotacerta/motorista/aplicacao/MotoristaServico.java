package br.com.rotacerta.motorista.aplicacao;

import br.com.rotacerta.compartilhado.excecao.RecursoNaoEncontradoException;
import br.com.rotacerta.motorista.aplicacao.porta.MotoristaRepositorio;
import br.com.rotacerta.motorista.dominio.DadosMotorista;
import br.com.rotacerta.motorista.dominio.Motorista;
import java.time.Clock;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Casos de uso de motoristas (RF03). */
@Service
public class MotoristaServico {

    private final MotoristaRepositorio repositorio;
    private final Clock relogio;

    public MotoristaServico(MotoristaRepositorio repositorio, Clock relogio) {
        this.repositorio = repositorio;
        this.relogio = relogio;
    }

    @Transactional
    public Motorista cadastrar(DadosMotorista dados) {
        return repositorio.salvar(Motorista.cadastrar(dados, relogio.instant()));
    }

    @Transactional
    public Motorista atualizar(UUID motoristaId, DadosMotorista dados) {
        Motorista motorista = buscar(motoristaId);
        motorista.atualizar(dados);
        return repositorio.salvar(motorista);
    }

    @Transactional
    public void desativar(UUID motoristaId) {
        Motorista motorista = buscar(motoristaId);
        motorista.desativar();
        repositorio.salvar(motorista);
    }

    @Transactional
    public Motorista reativar(UUID motoristaId) {
        Motorista motorista = buscar(motoristaId);
        motorista.reativar();
        return repositorio.salvar(motorista);
    }

    @Transactional(readOnly = true)
    public Motorista buscar(UUID motoristaId) {
        return repositorio.buscar(motoristaId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Motorista"));
    }

    @Transactional(readOnly = true)
    public List<Motorista> listar(boolean incluirInativos) {
        return repositorio.listar(incluirInativos);
    }
}
