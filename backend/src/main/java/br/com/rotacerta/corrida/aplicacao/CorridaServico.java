package br.com.rotacerta.corrida.aplicacao;

import br.com.rotacerta.compartilhado.dominio.RegraDeNegocioException;
import br.com.rotacerta.compartilhado.excecao.RecursoNaoEncontradoException;
import br.com.rotacerta.corrida.aplicacao.porta.CorridaRepositorio;
import br.com.rotacerta.corrida.dominio.Corrida;
import br.com.rotacerta.corrida.dominio.DetalhesCorrida;
import br.com.rotacerta.corrida.dominio.ModoDistancia;
import br.com.rotacerta.corrida.dominio.ParametrosDeCusto;
import br.com.rotacerta.corrida.dominio.Percurso;
import br.com.rotacerta.corrida.dominio.Ponto;
import br.com.rotacerta.jornada.aplicacao.JornadaServico;
import br.com.rotacerta.jornada.dominio.Jornada;
import br.com.rotacerta.mapa.aplicacao.ServicoDeRotas;
import br.com.rotacerta.mapa.dominio.LocalEncontrado;
import br.com.rotacerta.mapa.dominio.PerfilDeRota;
import br.com.rotacerta.mapa.dominio.Trajeto;
import br.com.rotacerta.veiculo.aplicacao.VeiculoServico;
import br.com.rotacerta.veiculo.dominio.TabelaDeDesgaste;
import br.com.rotacerta.veiculo.dominio.TipoCombustivel;
import br.com.rotacerta.veiculo.dominio.TipoVeiculo;
import br.com.rotacerta.veiculo.dominio.Veiculo;
import java.math.BigDecimal;
import java.time.Clock;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Casos de uso de corridas (RF07 a RF10, RF15). Fluxo detalhado em docs/arquitetura.md, seção 3.3. */
@Service
public class CorridaServico {

    private final CorridaRepositorio repositorio;
    private final JornadaServico jornadaServico;
    private final VeiculoServico veiculoServico;
    private final ServicoDeRotas servicoDeRotas;
    private final TabelaDeDesgaste tabelaDeDesgaste;
    private final Clock relogio;

    public CorridaServico(CorridaRepositorio repositorio, JornadaServico jornadaServico,
                          VeiculoServico veiculoServico, ServicoDeRotas servicoDeRotas,
                          TabelaDeDesgaste tabelaDeDesgaste, Clock relogio) {
        this.repositorio = repositorio;
        this.jornadaServico = jornadaServico;
        this.veiculoServico = veiculoServico;
        this.servicoDeRotas = servicoDeRotas;
        this.tabelaDeDesgaste = tabelaDeDesgaste;
        this.relogio = relogio;
    }

    @Transactional
    public Corrida registrar(UUID entregadorId, UUID jornadaId, RegistrarCorridaComando comando) {
        return repositorio.salvar(preparar(entregadorId, jornadaId, comando));
    }

    /** Calcula a corrida exatamente como seria registrada, sem salvar (RF09). */
    @Transactional(readOnly = true)
    public Corrida simular(UUID entregadorId, UUID jornadaId, RegistrarCorridaComando comando) {
        return preparar(entregadorId, jornadaId, comando);
    }

    @Transactional
    public Corrida atualizarDetalhes(UUID entregadorId, UUID jornadaId, UUID corridaId, DetalhesCorrida detalhes) {
        Corrida corrida = buscar(entregadorId, jornadaId, corridaId);
        corrida.atualizarDetalhes(detalhes);
        return repositorio.salvar(corrida);
    }

    @Transactional
    public void excluir(UUID entregadorId, UUID jornadaId, UUID corridaId) {
        repositorio.excluir(buscar(entregadorId, jornadaId, corridaId));
    }

    @Transactional(readOnly = true)
    public List<Corrida> listarDaJornada(UUID entregadorId, UUID jornadaId) {
        jornadaServico.buscar(entregadorId, jornadaId); // 404 se a jornada não for do entregador
        return repositorio.listarPorJornada(jornadaId, entregadorId);
    }

    @Transactional(readOnly = true)
    public List<Corrida> listarDasJornadas(UUID entregadorId, Collection<UUID> jornadaIds) {
        return jornadaIds.isEmpty() ? List.of() : repositorio.listarPorJornadas(jornadaIds, entregadorId);
    }

    private Corrida buscar(UUID entregadorId, UUID jornadaId, UUID corridaId) {
        return repositorio.buscar(corridaId, entregadorId)
                .filter(corrida -> corrida.jornadaId().equals(jornadaId))
                .orElseThrow(() -> new RecursoNaoEncontradoException("Corrida"));
    }

    private Corrida preparar(UUID entregadorId, UUID jornadaId, RegistrarCorridaComando comando) {
        Jornada jornada = jornadaServico.buscar(entregadorId, jornadaId);
        Veiculo veiculo = escolherVeiculo(entregadorId, jornada, comando.veiculoId());

        TipoCombustivel combustivel = comando.combustivel() != null ? comando.combustivel() : jornada.combustivel();
        BigDecimal precoLitro = precoDoLitro(comando, jornada, combustivel);
        ParametrosDeCusto parametros = new ParametrosDeCusto(combustivel, precoLitro, veiculo.consumoPara(combustivel),
                tabelaDeDesgaste.porKm(veiculo.tipo()));

        Percurso percurso = comando.distanciaManual()
                ? Percurso.manual(comando.origem(), comando.destino(), comando.distanciaKm())
                : percursoCalculado(comando, veiculo.tipo());

        return Corrida.registrar(entregadorId, jornada.id(), veiculo.id(), percurso, parametros,
                comando.detalhes(), relogio.instant());
    }

    /**
     * Preço informado na corrida ou, se não informado, o da jornada (RN06). O preço da jornada só vale
     * para o combustível da jornada: com outro combustível, o preço precisa vir na corrida (RN18).
     */
    private static BigDecimal precoDoLitro(RegistrarCorridaComando comando, Jornada jornada,
                                           TipoCombustivel combustivel) {
        if (comando.precoLitro() != null) {
            return comando.precoLitro();
        }
        if (combustivel != jornada.combustivel()) {
            throw new RegraDeNegocioException("Informe o preço do litro de %s: a jornada está com %s."
                    .formatted(combustivel.descricao(), jornada.combustivel().descricao()));
        }
        return jornada.precoLitro();
    }

    /** Veículo da corrida ou, se não informado, o padrão da jornada (RN05). */
    private Veiculo escolherVeiculo(UUID entregadorId, Jornada jornada, UUID veiculoInformado) {
        UUID veiculoId = veiculoInformado != null ? veiculoInformado : jornada.veiculoPadraoId();
        if (veiculoId == null) {
            throw new RegraDeNegocioException(
                    "Informe o veículo da corrida ou defina um veículo padrão na jornada.");
        }
        Veiculo veiculo = veiculoServico.buscar(entregadorId, veiculoId);
        veiculo.garantirAtivo();
        return veiculo;
    }

    private Percurso percursoCalculado(RegistrarCorridaComando comando, TipoVeiculo tipoVeiculo) {
        if (comando.origem() == null || comando.origem().isBlank()
                || comando.destino() == null || comando.destino().isBlank()) {
            throw new RegraDeNegocioException("Informe origem e destino, ou a distância percorrida.");
        }
        Trajeto trajeto = servicoDeRotas.calcular(comando.origem(), comando.destino(), perfilPara(tipoVeiculo));
        return new Percurso(ponto(trajeto.origem()), ponto(trajeto.destino()), trajeto.distanciaKm(),
                trajeto.duracaoMinutos(), ModoDistancia.ROTA_CALCULADA);
    }

    private static PerfilDeRota perfilPara(TipoVeiculo tipo) {
        return switch (tipo) {
            case MOTO -> PerfilDeRota.MOTO;
            case CARRO -> PerfilDeRota.CARRO;
        };
    }

    private static Ponto ponto(LocalEncontrado local) {
        return new Ponto(local.endereco(), local.coordenada().latitude(), local.coordenada().longitude());
    }
}
