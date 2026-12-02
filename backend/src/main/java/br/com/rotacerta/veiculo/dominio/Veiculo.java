package br.com.rotacerta.veiculo.dominio;

import br.com.rotacerta.compartilhado.dominio.RegraDeNegocioException;
import br.com.rotacerta.compartilhado.dominio.Validar;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;

/** Veículo de um entregador, com o consumo médio para cada combustível que aceita. */
public final class Veiculo {

    static final BigDecimal CONSUMO_MINIMO = BigDecimal.ONE;
    static final BigDecimal CONSUMO_MAXIMO = new BigDecimal("100");
    static final int ANO_MINIMO = 1950;
    static final int ANO_MAXIMO = 2100;
    static final int MAXIMO_ITENS_DESGASTE = 20;
    static final int ESCALA_DESGASTE_POR_KM = 4;

    /** Placa no padrão antigo (ABC1234) ou Mercosul (ABC1D23). */
    private static final Pattern PADRAO_PLACA = Pattern.compile("^[A-Z]{3}[0-9][A-Z0-9][0-9]{2}$");

    private final UUID id;
    private final UUID entregadorId;
    private final Instant criadoEm;
    private String apelido;
    private TipoVeiculo tipo;
    private String marca;
    private String modelo;
    private Integer ano;
    private String placa;
    private Map<TipoCombustivel, BigDecimal> consumos;
    private List<ItemDeDesgaste> itensDesgaste;
    private boolean ativo;

    private Veiculo(UUID id, UUID entregadorId, DadosVeiculo dados, boolean ativo, Instant criadoEm) {
        this.id = Validar.obrigatorio(id, "id");
        this.entregadorId = Validar.obrigatorio(entregadorId, "entregador");
        this.criadoEm = Validar.obrigatorio(criadoEm, "criadoEm");
        this.ativo = ativo;
        aplicar(dados);
    }

    public static Veiculo cadastrar(UUID entregadorId, DadosVeiculo dados, Instant agora) {
        return new Veiculo(UUID.randomUUID(), entregadorId, dados, true, agora);
    }

    public static Veiculo reconstituir(UUID id, UUID entregadorId, DadosVeiculo dados, boolean ativo, Instant criadoEm) {
        return new Veiculo(id, entregadorId, dados, ativo, criadoEm);
    }

    public void atualizar(DadosVeiculo dados) {
        aplicar(dados);
    }

    /** Veículos não são apagados porque corridas antigas fazem referência a eles (RN09). */
    public void desativar() {
        this.ativo = false;
    }

    public void reativar() {
        this.ativo = true;
    }

    /** Consumo em km/l para o combustível; falha se o veículo não aceitar esse combustível (RN06). */
    public BigDecimal consumoPara(TipoCombustivel combustivel) {
        BigDecimal consumo = consumos.get(combustivel);
        if (consumo == null) {
            throw new RegraDeNegocioException("O veículo \"%s\" não tem consumo cadastrado para %s."
                    .formatted(apelido, combustivel.descricao()));
        }
        return consumo;
    }

    /**
     * Soma do custo por km de todos os itens de desgaste, com 4 casas (RN16).
     * Zero quando nenhum item foi cadastrado.
     */
    public BigDecimal custoDesgastePorKm() {
        return itensDesgaste.stream()
                .map(ItemDeDesgaste::custoPorKm)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(ESCALA_DESGASTE_POR_KM, RoundingMode.HALF_UP);
    }

    public void garantirAtivo() {
        if (!ativo) {
            throw new RegraDeNegocioException("O veículo \"%s\" está desativado.".formatted(apelido));
        }
    }

    private void aplicar(DadosVeiculo dados) {
        Validar.obrigatorio(dados, "dados do veículo");
        this.apelido = Validar.textoObrigatorio(dados.apelido(), "apelido", 60);
        this.tipo = Validar.obrigatorio(dados.tipo(), "tipo");
        this.marca = Validar.textoOpcional(dados.marca(), "marca", 60);
        this.modelo = Validar.textoOpcional(dados.modelo(), "modelo", 60);
        this.ano = validarAno(dados.ano());
        this.placa = normalizarPlaca(dados.placa());
        this.consumos = validarConsumos(dados.consumos());
        this.itensDesgaste = validarItensDesgaste(dados.itensDesgaste());
    }

    private static List<ItemDeDesgaste> validarItensDesgaste(List<ItemDeDesgaste> itens) {
        if (itens == null) {
            return List.of();
        }
        if (itens.size() > MAXIMO_ITENS_DESGASTE) {
            throw new RegraDeNegocioException(
                    "Cadastre no máximo " + MAXIMO_ITENS_DESGASTE + " itens de desgaste por veículo.");
        }
        itens.forEach(item -> Validar.obrigatorio(item, "item de desgaste"));
        return List.copyOf(itens);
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

    public UUID entregadorId() {
        return entregadorId;
    }

    public String apelido() {
        return apelido;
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

    public Map<TipoCombustivel, BigDecimal> consumos() {
        return Collections.unmodifiableMap(consumos);
    }

    public List<ItemDeDesgaste> itensDesgaste() {
        return itensDesgaste;
    }

    public boolean ativo() {
        return ativo;
    }

    public Instant criadoEm() {
        return criadoEm;
    }
}
