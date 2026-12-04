package br.com.rotacerta.viagem.dominio;

import br.com.rotacerta.compartilhado.dominio.Periodo;
import br.com.rotacerta.compartilhado.dominio.RegraDeNegocioException;
import br.com.rotacerta.compartilhado.dominio.Validar;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Viagem da frota: um veículo, um motorista e os passageiros, saindo de um local, passando pelos destinos
 * e voltando num horário previsto (RF06). Guarda o custo de combustível e de desgaste calculado ao salvar.
 *
 * <p>As regras que dependem de outras viagens (choque de horário, RN20 a RN22) e de outros cadastros
 * (CNH, afastamento, lotação) ficam no serviço de aplicação, que tem acesso a eles.
 */
public final class Viagem {

    static final Duration DURACAO_MAXIMA = Duration.ofDays(31);
    static final int MAXIMO_PASSAGEIROS = 60;
    static final int TAMANHO_MAXIMO_PORTARIA = 20;

    /** Letras, números, barra, ponto e hífen; começa com letra ou número (ex.: 75, 75/2026, OT-75). */
    private static final Pattern PADRAO_PORTARIA = Pattern.compile("^[A-Z0-9][A-Z0-9/.-]*$");

    private final UUID id;
    private final Instant criadaEm;
    private UUID veiculoId;
    private UUID motoristaId;
    private List<UUID> passageiroIds;
    private Periodo periodo;
    private String observacao;
    private String portaria;
    private Percurso percurso;
    private ParametrosDeCusto parametros;
    private CustoCombustivel custoCombustivel;
    private BigDecimal custoDesgaste;
    private boolean cancelada;
    private String motivoCancelamento;
    private Instant canceladaEm;

    private Viagem(UUID id, Instant criadaEm) {
        this.id = Validar.obrigatorio(id, "id");
        this.criadaEm = Validar.obrigatorio(criadaEm, "criadaEm");
    }

    /** Cria a viagem e calcula o custo. Ainda não confere a agenda: isso é papel do serviço. */
    public static Viagem agendar(DadosViagem dados, Percurso percurso, ParametrosDeCusto parametros, Instant agora) {
        Viagem viagem = new Viagem(UUID.randomUUID(), agora);
        viagem.aplicar(dados, percurso, parametros);
        return viagem;
    }

    /** Recria uma viagem persistida, com o custo que foi gravado (snapshot, RN08). */
    public static Viagem reconstituir(UUID id, DadosViagem dados, Percurso percurso, ParametrosDeCusto parametros,
                                      CustoCombustivel custoCombustivel, BigDecimal custoDesgaste, boolean cancelada,
                                      String motivoCancelamento, Instant canceladaEm, Instant criadaEm) {
        Viagem viagem = new Viagem(id, criadaEm);
        viagem.aplicarDados(dados);
        viagem.percurso = Validar.obrigatorio(percurso, "percurso");
        viagem.parametros = Validar.obrigatorio(parametros, "parâmetros de custo");
        viagem.custoCombustivel = Validar.obrigatorio(custoCombustivel, "custo de combustível");
        viagem.custoDesgaste = custoDesgaste == null ? BigDecimal.ZERO.setScale(2) : custoDesgaste;
        viagem.cancelada = cancelada;
        viagem.motivoCancelamento = motivoCancelamento;
        viagem.canceladaEm = canceladaEm;
        return viagem;
    }

    /** Edita a viagem e recalcula o custo com os parâmetros atuais (RN08). */
    public void alterar(DadosViagem dados, Percurso novoPercurso, ParametrosDeCusto novosParametros) {
        garantirNaoCancelada();
        aplicar(dados, novoPercurso, novosParametros);
    }

    /**
     * O veículo voltou antes do previsto: o retorno passa a ser agora e libera a agenda (RN32).
     * O custo não muda, porque a distância é a da viagem planejada.
     */
    public void registrarRetorno(Instant agora) {
        garantirNaoCancelada();
        Validar.obrigatorio(agora, "agora");
        if (!periodo.contem(agora)) {
            throw new RegraDeNegocioException(agora.isBefore(periodo.inicio())
                    ? "A viagem ainda não saiu. Para desistir dela, cancele."
                    : "A viagem já voltou.");
        }
        if (!agora.isAfter(periodo.inicio())) {
            throw new RegraDeNegocioException("A viagem acabou de sair. Para desistir dela, cancele.");
        }
        this.periodo = new Periodo(periodo.inicio(), agora);
    }

    /** Cancelada, a viagem continua no histórico mas libera veículo, motorista e passageiros (RN24). */
    public void cancelar(String motivo, Instant agora) {
        garantirNaoCancelada();
        this.motivoCancelamento = Validar.textoOpcional(motivo, "motivo do cancelamento", 300);
        this.canceladaEm = Validar.obrigatorio(agora, "agora");
        this.cancelada = true;
    }

    public SituacaoViagem situacao(Instant agora) {
        if (cancelada) {
            return SituacaoViagem.CANCELADA;
        }
        if (agora.isBefore(periodo.inicio())) {
            return SituacaoViagem.AGENDADA;
        }
        return periodo.contem(agora) ? SituacaoViagem.EM_ANDAMENTO : SituacaoViagem.CONCLUIDA;
    }

    /** {@code true} se a viagem está valendo e ocupa algum instante do período. */
    public boolean ocupa(Periodo outro) {
        return !cancelada && periodo.cruzaCom(outro);
    }

    public boolean levaPassageiro(UUID passageiroId) {
        return passageiroIds.contains(passageiroId);
    }

    /** Combustível + desgaste. As despesas ficam fora porque são lançadas à parte (RN26). */
    public BigDecimal custoDeRodagem() {
        return custoCombustivel.valor().add(custoDesgaste);
    }

    /**
     * Valida e monta o período da viagem: retorno depois da saída e no máximo 31 dias (RN18).
     * Fica aqui, e não no {@link Periodo}, para as mensagens falarem de saída e retorno.
     */
    public static Periodo periodoDe(Instant saida, Instant retorno) {
        if (saida == null) {
            throw new RegraDeNegocioException("Informe a data e a hora de saída.");
        }
        if (retorno == null) {
            throw new RegraDeNegocioException("Informe a data e a hora de retorno.");
        }
        if (!retorno.isAfter(saida)) {
            throw new RegraDeNegocioException("O retorno deve ser depois da saída.");
        }
        Periodo periodo = new Periodo(saida, retorno);
        if (periodo.duracao().compareTo(DURACAO_MAXIMA) > 0) {
            throw new RegraDeNegocioException("Uma viagem pode durar no máximo " + DURACAO_MAXIMA.toDays() + " dias.");
        }
        return periodo;
    }

    private void aplicar(DadosViagem dados, Percurso novoPercurso, ParametrosDeCusto novosParametros) {
        aplicarDados(dados);
        this.percurso = Validar.obrigatorio(novoPercurso, "percurso");
        this.parametros = Validar.obrigatorio(novosParametros, "parâmetros de custo");
        this.custoCombustivel = CalculadoraDeCombustivel.calcular(percurso.distanciaKm(), parametros);
        this.custoDesgaste = CalculadoraDeDesgaste.calcular(percurso.distanciaKm(), parametros.custoDesgastePorKm());
    }

    private void aplicarDados(DadosViagem dados) {
        Validar.obrigatorio(dados, "dados da viagem");
        this.veiculoId = Validar.obrigatorio(dados.veiculoId(), "veículo");
        this.motoristaId = Validar.obrigatorio(dados.motoristaId(), "motorista");
        this.passageiroIds = validarPassageiros(dados.passageiroIds());
        this.periodo = periodoDe(dados.saida(), dados.retorno());
        this.observacao = Validar.textoOpcional(dados.observacao(), "observação", 500);
        this.portaria = normalizarPortaria(dados.portaria());
    }

    /** Portarias são guardadas em maiúsculas e sem espaços: " 75/2026 " e "75/2026" são a mesma (RN29). */
    public static String normalizarPortaria(String portaria) {
        String texto = Validar.textoOpcional(portaria, "portaria", TAMANHO_MAXIMO_PORTARIA);
        if (texto == null) {
            return null;
        }
        String normalizada = texto.replaceAll("\\s+", "").toUpperCase(Locale.ROOT);
        if (!PADRAO_PORTARIA.matcher(normalizada).matches()) {
            throw new RegraDeNegocioException("Portaria inválida. Use números e letras, como 75 ou 75/2026.");
        }
        return normalizada;
    }

    private static List<UUID> validarPassageiros(List<UUID> ids) {
        if (ids == null) {
            return List.of();
        }
        if (ids.stream().anyMatch(Objects::isNull)) {
            throw new RegraDeNegocioException("Passageiro inválido na lista.");
        }
        List<UUID> unicos = List.copyOf(new LinkedHashSet<>(ids));
        if (unicos.size() > MAXIMO_PASSAGEIROS) {
            throw new RegraDeNegocioException("Uma viagem tem no máximo " + MAXIMO_PASSAGEIROS + " passageiros.");
        }
        return unicos;
    }

    private void garantirNaoCancelada() {
        if (cancelada) {
            throw new RegraDeNegocioException("A viagem foi cancelada e não pode mais ser alterada.");
        }
    }

    public UUID id() {
        return id;
    }

    public UUID veiculoId() {
        return veiculoId;
    }

    public UUID motoristaId() {
        return motoristaId;
    }

    public List<UUID> passageiroIds() {
        return passageiroIds;
    }

    public Periodo periodo() {
        return periodo;
    }

    public Instant saida() {
        return periodo.inicio();
    }

    public Instant retorno() {
        return periodo.fim();
    }

    public String observacao() {
        return observacao;
    }

    public String portaria() {
        return portaria;
    }

    public Percurso percurso() {
        return percurso;
    }

    public ParametrosDeCusto parametros() {
        return parametros;
    }

    public CustoCombustivel custoCombustivel() {
        return custoCombustivel;
    }

    public BigDecimal custoDesgaste() {
        return custoDesgaste;
    }

    public boolean cancelada() {
        return cancelada;
    }

    public String motivoCancelamento() {
        return motivoCancelamento;
    }

    public Instant canceladaEm() {
        return canceladaEm;
    }

    public Instant criadaEm() {
        return criadaEm;
    }
}
