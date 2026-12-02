package br.com.rotacerta.despesa.dominio;

import br.com.rotacerta.compartilhado.dominio.RegraDeNegocioException;
import br.com.rotacerta.compartilhado.dominio.Validar;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** Um gasto da jornada que não é combustível (RF11). */
public final class Despesa {

    static final BigDecimal VALOR_MAXIMO = new BigDecimal("100000");

    private final UUID id;
    private final UUID entregadorId;
    private final UUID jornadaId;
    private final Instant registradaEm;
    private CategoriaDespesa categoria;
    private String descricao;
    private BigDecimal valor;

    private Despesa(UUID id, UUID entregadorId, UUID jornadaId, DadosDespesa dados, Instant registradaEm) {
        this.id = Validar.obrigatorio(id, "id");
        this.entregadorId = Validar.obrigatorio(entregadorId, "entregador");
        this.jornadaId = Validar.obrigatorio(jornadaId, "jornada");
        this.registradaEm = Validar.obrigatorio(registradaEm, "registradaEm");
        aplicar(dados);
    }

    public static Despesa registrar(UUID entregadorId, UUID jornadaId, DadosDespesa dados, Instant agora) {
        return new Despesa(UUID.randomUUID(), entregadorId, jornadaId, dados, agora);
    }

    public static Despesa reconstituir(UUID id, UUID entregadorId, UUID jornadaId, DadosDespesa dados,
                                       Instant registradaEm) {
        return new Despesa(id, entregadorId, jornadaId, dados, registradaEm);
    }

    public void atualizar(DadosDespesa dados) {
        aplicar(dados);
    }

    private void aplicar(DadosDespesa dados) {
        Validar.obrigatorio(dados, "dados da despesa");
        CategoriaDespesa novaCategoria = Validar.obrigatorio(dados.categoria(), "categoria");
        String novaDescricao = Validar.textoOpcional(dados.descricao(), "descrição", 200);
        if (novaCategoria == CategoriaDespesa.OUTROS && novaDescricao == null) {
            throw new RegraDeNegocioException("Descreva a despesa quando a categoria for \"Outros\".");
        }
        this.categoria = novaCategoria;
        this.descricao = novaDescricao;
        this.valor = Validar.positivo(dados.valor(), "valor", VALOR_MAXIMO, 2);
    }

    public UUID id() {
        return id;
    }

    public UUID entregadorId() {
        return entregadorId;
    }

    public UUID jornadaId() {
        return jornadaId;
    }

    public CategoriaDespesa categoria() {
        return categoria;
    }

    public String descricao() {
        return descricao;
    }

    public BigDecimal valor() {
        return valor;
    }

    public Instant registradaEm() {
        return registradaEm;
    }
}
