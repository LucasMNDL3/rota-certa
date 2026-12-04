package br.com.rotacerta.passageiro.aplicacao;

import br.com.rotacerta.compartilhado.excecao.ConflitoException;
import br.com.rotacerta.compartilhado.excecao.RecursoNaoEncontradoException;
import br.com.rotacerta.passageiro.aplicacao.porta.PassageiroRepositorio;
import br.com.rotacerta.passageiro.dominio.DadosPassageiro;
import br.com.rotacerta.passageiro.dominio.Passageiro;
import java.time.Clock;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Casos de uso de passageiros (RF05). */
@Service
public class PassageiroServico {

    private static final UUID NENHUM = new UUID(0, 0);

    private final PassageiroRepositorio repositorio;
    private final Clock relogio;

    public PassageiroServico(PassageiroRepositorio repositorio, Clock relogio) {
        this.repositorio = repositorio;
        this.relogio = relogio;
    }

    @Transactional
    public Passageiro cadastrar(DadosPassageiro dados) {
        Passageiro passageiro = Passageiro.cadastrar(dados, relogio.instant());
        garantirDocumentoLivre(passageiro.documento(), NENHUM);
        return repositorio.salvar(passageiro);
    }

    @Transactional
    public Passageiro atualizar(UUID passageiroId, DadosPassageiro dados) {
        Passageiro passageiro = buscar(passageiroId);
        passageiro.atualizar(dados);
        garantirDocumentoLivre(passageiro.documento(), passageiro.id());
        return repositorio.salvar(passageiro);
    }

    @Transactional
    public void desativar(UUID passageiroId) {
        Passageiro passageiro = buscar(passageiroId);
        passageiro.desativar();
        repositorio.salvar(passageiro);
    }

    @Transactional
    public Passageiro reativar(UUID passageiroId) {
        Passageiro passageiro = buscar(passageiroId);
        passageiro.reativar();
        return repositorio.salvar(passageiro);
    }

    @Transactional(readOnly = true)
    public Passageiro buscar(UUID passageiroId) {
        return repositorio.buscar(passageiroId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Passageiro"));
    }

    /** Busca os passageiros na ordem pedida, sem repetir; falha se algum não existir. */
    @Transactional(readOnly = true)
    public List<Passageiro> buscarVarios(Collection<UUID> ids) {
        Set<UUID> unicos = new LinkedHashSet<>(ids);
        if (unicos.isEmpty()) {
            return List.of();
        }
        Map<UUID, Passageiro> encontrados = repositorio.buscarVarios(unicos).stream()
                .collect(Collectors.toMap(Passageiro::id, Function.identity()));
        return unicos.stream()
                .map(id -> {
                    Passageiro passageiro = encontrados.get(id);
                    if (passageiro == null) {
                        throw new RecursoNaoEncontradoException("Passageiro");
                    }
                    return passageiro;
                })
                .toList();
    }

    @Transactional(readOnly = true)
    public List<Passageiro> listar(boolean incluirInativos) {
        return repositorio.listar(incluirInativos);
    }

    private void garantirDocumentoLivre(String documento, UUID ignorarId) {
        if (documento != null && repositorio.existeDocumento(documento, ignorarId)) {
            throw new ConflitoException("Já existe um passageiro com o documento " + documento + ".");
        }
    }
}
