package br.com.rotacerta.viagem.dominio;

import br.com.rotacerta.compartilhado.dominio.RegraDeNegocioException;
import br.com.rotacerta.compartilhado.dominio.Validar;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** Um gasto da viagem que não é combustível: alimentação, pedágio, hospedagem e outros (RF12). */
public final class Despesa {

    static final BigDecimal VALOR_MAXIMO = new BigDecimal("100000");

    private final UUID id;
    private final UUID viagemId;
    private final Instant registradaEm;
    private CategoriaDespesa categoria;
    private String descricao;
    private BigDecimal valor;

    private Despesa(UUID id, UUID viagemId, DadosDespesa dados, Instant registradaEm) {
        this.id = Validar.obrigatorio(id, "id");
        this.viagemId = Validar.obrigatorio(viagemId, "viagem");
        this.registradaEm = Validar.obrigatorio(registradaEm, "registradaEm");
        aplicar(dados);
    }

    public static Despesa registrar(UUID viagemId, DadosDespesa dados, Instant agora) {
        return new Despesa(UUID.randomUUID(), viagemId, dados, agora);
    }

    public static Despesa reconstituir(UUID id, UUID viagemId, DadosDespesa dados, Instant registradaEm) {
        return new Despesa(id, viagemId, dados, registradaEm);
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

    public UUID viagemId() {
        return viagemId;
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
