package br.com.rotacerta.veiculo.dominio;

import br.com.rotacerta.compartilhado.dominio.Periodo;
import br.com.rotacerta.compartilhado.dominio.RegraDeNegocioException;
import br.com.rotacerta.compartilhado.dominio.Validar;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.Collections;
import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Veículo da frota (carro, caminhonete, van, caminhão ou guincho), identificado pelo prefixo, com os lugares
 * para passageiros, a categoria de CNH exigida e o consumo por combustível.
 */
public final class Veiculo {

    static final int TAMANHO_MAXIMO_PREFIXO = 20;
    static final int LUGARES_MAXIMO = 60;
    /** Acima disso o veículo é de transporte de passageiros e exige CNH D (CTB, art. 143). */
    static final int LUGARES_MAXIMO_CATEGORIA_B_C = 8;
    static final BigDecimal CONSUMO_MINIMO = BigDecimal.ONE;
    static final BigDecimal CONSUMO_MAXIMO = new BigDecimal("100");
    static final int ANO_MINIMO = 1950;
    static final int ANO_MAXIMO = 2100;

    /** Placa no padrão antigo (ABC1234) ou Mercosul (ABC1D23). */
    private static final Pattern PADRAO_PLACA = Pattern.compile("^[A-Z]{3}[0-9][A-Z0-9][0-9]{2}$");
    /** Letras, números, hífen, barra e espaço; começa com letra ou número (ex.: V-01, AMB 03, 12/A). */
    private static final Pattern PADRAO_PREFIXO = Pattern.compile("^[A-Z0-9][A-Z0-9 /-]*$");

    private final UUID id;
    private final Instant criadoEm;
    private String prefixo;
    private TipoVeiculo tipo;
    private String marca;
    private String modelo;
    private Integer ano;
    private String placa;
    private int lugares;
    private CategoriaCnh categoriaCnh;
    private Map<TipoCombustivel, BigDecimal> consumos;
    private boolean ativo;
    private Indisponibilidade indisponibilidade;

    private Veiculo(UUID id, DadosVeiculo dados, boolean ativo, Instant criadoEm) {
        this.id = Validar.obrigatorio(id, "id");
        this.criadoEm = Validar.obrigatorio(criadoEm, "criadoEm");
        this.ativo = ativo;
        aplicar(dados);
    }

    public static Veiculo cadastrar(DadosVeiculo dados, Instant agora) {
        return new Veiculo(UUID.randomUUID(), dados, true, agora);
    }

    public static Veiculo reconstituir(UUID id, DadosVeiculo dados, boolean ativo, Instant criadoEm) {
        return reconstituir(id, dados, ativo, null, criadoEm);
    }

    /** @param indisponibilidade marcada à mão, ou {@code null} */
    public static Veiculo reconstituir(UUID id, DadosVeiculo dados, boolean ativo,
                                       Indisponibilidade indisponibilidade, Instant criadoEm) {
        Veiculo veiculo = new Veiculo(id, dados, ativo, criadoEm);
        veiculo.indisponibilidade = indisponibilidade;
        return veiculo;
    }

    public void atualizar(DadosVeiculo dados) {
        aplicar(dados);
    }

    /**
     * Tira o veículo da escala a partir de agora: em uso sem viagem marcada ou em manutenção (RN30).
     * Trocar só a previsão mantém o início; trocar o motivo começa de novo agora.
     *
     * @param previsao quando deve voltar a ficar disponível; {@code null} = até ser liberado
     */
    public void marcarIndisponivel(MotivoIndisponibilidade motivo, Instant agora, Instant previsao) {
        garantirAtivo();
        Validar.obrigatorio(motivo, "motivo");
        Validar.obrigatorio(agora, "agora");
        if (previsao != null && !previsao.isAfter(agora)) {
            throw new RegraDeNegocioException("A previsão de liberação deve ser depois de agora.");
        }
        boolean mesmoMotivo = indisponibilidade != null && indisponibilidade.motivo() == motivo
                && indisponibilidade.vigenteEm(agora);
        Instant desde = mesmoMotivo ? indisponibilidade.desde() : agora;
        this.indisponibilidade = new Indisponibilidade(motivo, desde, previsao);
    }

    /** Volta para a escala: a situação passa a vir só da agenda. */
    public void liberar() {
        this.indisponibilidade = null;
    }

    /** Indisponibilidade marcada à mão que cruza o período, se houver. */
    public Optional<Indisponibilidade> indisponivelDurante(Periodo periodo) {
        return indisponibilidade().filter(marcada -> marcada.cruzaCom(periodo));
    }

    /** Veículos não são apagados porque viagens antigas fazem referência a eles. Desativado, sai da escala. */
    public void desativar() {
        this.ativo = false;
    }

    public void reativar() {
        this.ativo = true;
    }

    /** Consumo em km/l para o combustível; falha se o veículo não aceitar esse combustível. */
    public BigDecimal consumoPara(TipoCombustivel combustivel) {
        BigDecimal consumo = consumos.get(combustivel);
        if (consumo == null) {
            throw new RegraDeNegocioException("O veículo %s não tem consumo cadastrado para %s."
                    .formatted(prefixo, combustivel.descricao()));
        }
        return consumo;
    }

    public void garantirAtivo() {
        if (!ativo) {
            throw new RegraDeNegocioException("O veículo %s está desativado.".formatted(prefixo));
        }
    }

    /** A viagem não pode levar mais passageiros do que o veículo comporta (RN03). */
    public void garantirLugaresPara(int passageiros) {
        if (passageiros > lugares) {
            throw new RegraDeNegocioException("O veículo %s tem %d %s para passageiros e a viagem tem %d."
                    .formatted(prefixo, lugares, lugares == 1 ? "lugar" : "lugares", passageiros));
        }
    }

    private void aplicar(DadosVeiculo dados) {
        Validar.obrigatorio(dados, "dados do veículo");
        this.prefixo = normalizarPrefixo(dados.prefixo());
        this.tipo = Validar.obrigatorio(dados.tipo(), "tipo");
        this.marca = Validar.textoOpcional(dados.marca(), "marca", 60);
        this.modelo = Validar.textoOpcional(dados.modelo(), "modelo", 60);
        this.ano = validarAno(dados.ano());
        this.placa = normalizarPlaca(dados.placa());
        this.lugares = validarLugares(dados.lugares());
        this.categoriaCnh = validarCategoria(dados.categoriaCnh(), lugares);
        this.consumos = validarConsumos(dados.consumos());
    }

    /** Prefixos são guardados em maiúsculas e sem espaços repetidos: "v-01" e "V-01" são o mesmo (RN02). */
    public static String normalizarPrefixo(String prefixo) {
        String normalizado = Validar.textoObrigatorio(prefixo, "prefixo", TAMANHO_MAXIMO_PREFIXO)
                .replaceAll("\\s+", " ")
                .toUpperCase(Locale.ROOT);
        if (!PADRAO_PREFIXO.matcher(normalizado).matches()) {
            throw new RegraDeNegocioException("Prefixo inválido. Use letras, números, hífen ou barra, como V-01.");
        }
        return normalizado;
    }

    private static int validarLugares(Integer lugares) {
        Validar.obrigatorio(lugares, "lugares");
        if (lugares < 0 || lugares > LUGARES_MAXIMO) {
            throw new RegraDeNegocioException("Os lugares para passageiros devem estar entre 0 e " + LUGARES_MAXIMO + ".");
        }
        return lugares;
    }

    /** A categoria exigida é B, C, D ou E; com mais de 8 lugares para passageiros, no mínimo D (RN11). */
    private static CategoriaCnh validarCategoria(CategoriaCnh categoria, int lugares) {
        Validar.obrigatorio(categoria, "categoria de CNH exigida");
        if (!categoria.podeSerExigidaPorVeiculo()) {
            throw new RegraDeNegocioException("A CNH exigida pelo veículo deve ser B, C, D ou E.");
        }
        if (lugares > LUGARES_MAXIMO_CATEGORIA_B_C && !categoria.cobre(CategoriaCnh.D)) {
            throw new RegraDeNegocioException(
                    "Veículo com mais de " + LUGARES_MAXIMO_CATEGORIA_B_C + " lugares para passageiros exige CNH D ou E.");
        }
        return categoria;
    }

    private static Integer validarAno(Integer ano) {
        if (ano != null && (ano < ANO_MINIMO || ano > ANO_MAXIMO)) {
            throw new RegraDeNegocioException("Ano do veículo inválido.");
        }
        return ano;
    }

    static String normalizarPlaca(String placa) {
        if (placa == null || placa.isBlank()) {
            return null;
        }
        String normalizada = placa.replaceAll("[\\s-]", "").toUpperCase(Locale.ROOT);
        if (!PADRAO_PLACA.matcher(normalizada).matches()) {
            throw new RegraDeNegocioException("Placa inválida. Use o formato ABC1234 ou ABC1D23.");
        }
        return normalizada;
    }

    /** Exige ao menos um combustível com consumo entre 1 e 100 km/l (RN04). */
    private static Map<TipoCombustivel, BigDecimal> validarConsumos(Map<TipoCombustivel, BigDecimal> consumos) {
        if (consumos == null || consumos.isEmpty()) {
            throw new RegraDeNegocioException("Informe o consumo do veículo para pelo menos um combustível.");
        }
        Map<TipoCombustivel, BigDecimal> validados = new EnumMap<>(TipoCombustivel.class);
        consumos.forEach((combustivel, consumo) -> {
            Validar.obrigatorio(combustivel, "combustível");
            if (consumo == null || consumo.compareTo(CONSUMO_MINIMO) < 0 || consumo.compareTo(CONSUMO_MAXIMO) > 0) {
                throw new RegraDeNegocioException(
                        "O consumo com %s deve estar entre 1 e 100 km/l.".formatted(combustivel.descricao()));
            }
            validados.put(combustivel, consumo.setScale(2, RoundingMode.HALF_UP));
        });
        return validados;
    }

    public UUID id() {
        return id;
    }

    public String prefixo() {
        return prefixo;
    }

    public TipoVeiculo tipo() {
        return tipo;
    }

    public String marca() {
        return marca;
    }

    public String modelo() {
        return modelo;
    }

    public Integer ano() {
        return ano;
    }

    public String placa() {
        return placa;
    }

    public int lugares() {
        return lugares;
    }

    public CategoriaCnh categoriaCnh() {
        return categoriaCnh;
    }

    public Map<TipoCombustivel, BigDecimal> consumos() {
        return Collections.unmodifiableMap(consumos);
    }

    public boolean ativo() {
        return ativo;
    }

    /** A indisponibilidade marcada à mão, mesmo que a previsão de liberação já tenha passado. */
    public Optional<Indisponibilidade> indisponibilidade() {
        return Optional.ofNullable(indisponibilidade);
    }

    public Instant criadoEm() {
        return criadoEm;
    }
}
