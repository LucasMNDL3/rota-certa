package br.com.rotacerta.jornada.dominio;

import br.com.rotacerta.compartilhado.dominio.Validar;
import br.com.rotacerta.veiculo.dominio.TipoCombustivel;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Um dia trabalhado. Agrupa corridas e despesas e define o combustível e o preço do litro do dia.
 * Existe no máximo uma jornada por data para cada entregador (RN03), regra garantida pelo serviço e pelo banco.
 */
public final class Jornada {

    /** Limite de sanidade para o preço do litro, em reais. */
    static final BigDecimal PRECO_MAXIMO_LITRO = new BigDecimal("50");

    private final UUID id;
    private final UUID entregadorId;
    private final Instant criadoEm;
    private LocalDate data;
    private UUID veiculoPadraoId;
    private TipoCombustivel combustivel;
    private BigDecimal precoLitro;
    private String observacao;

    private Jornada(UUID id, UUID entregadorId, DadosJornada dados, Instant criadoEm) {
        this.id = Validar.obrigatorio(id, "id");
        this.entregadorId = Validar.obrigatorio(entregadorId, "entregador");
        this.criadoEm = Validar.obrigatorio(criadoEm, "criadoEm");
        aplicar(dados);
    }

    public static Jornada abrir(UUID entregadorId, DadosJornada dados, Instant agora) {
        return new Jornada(UUID.randomUUID(), entregadorId, dados, agora);
    }

    public static Jornada reconstituir(UUID id, UUID entregadorId, DadosJornada dados, Instant criadoEm) {
        return new Jornada(id, entregadorId, dados, criadoEm);
    }

    public void atualizar(DadosJornada dados) {
        aplicar(dados);
    }

    private void aplicar(DadosJornada dados) {
        Validar.obrigatorio(dados, "dados da jornada");
        this.data = Validar.obrigatorio(dados.data(), "data");
        this.veiculoPadraoId = dados.veiculoPadraoId();
        this.combustivel = Validar.obrigatorio(dados.combustivel(), "combustível");
        this.precoLitro = Validar.positivo(dados.precoLitro(), "preço do litro", PRECO_MAXIMO_LITRO, 3);
        this.observacao = Validar.textoOpcional(dados.observacao(), "observação", 500);
    }

    public UUID id() {
        return id;
    }

    public UUID entregadorId() {
        return entregadorId;
    }

    public LocalDate data() {
        return data;
    }

    public UUID veiculoPadraoId() {
        return veiculoPadraoId;
    }

    public TipoCombustivel combustivel() {
        return combustivel;
    }

    public BigDecimal precoLitro() {
        return precoLitro;
    }

    public String observacao() {
        return observacao;
    }

    public Instant criadoEm() {
        return criadoEm;
    }
}
