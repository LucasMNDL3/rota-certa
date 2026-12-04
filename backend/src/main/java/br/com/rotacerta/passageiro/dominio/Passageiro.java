package br.com.rotacerta.passageiro.dominio;

import br.com.rotacerta.compartilhado.dominio.RegraDeNegocioException;
import br.com.rotacerta.compartilhado.dominio.Validar;
import java.time.Instant;
import java.util.Locale;
import java.util.UUID;

/** Pessoa transportada nas viagens. Cadastrada uma vez e escolhida em cada viagem (RF05). */
public final class Passageiro {

    static final int TAMANHO_MAXIMO_DOCUMENTO = 20;

    private final UUID id;
    private final Instant criadoEm;
    private String nome;
    private String documento;
    private String telefone;
    private boolean ativo;

    private Passageiro(UUID id, DadosPassageiro dados, boolean ativo, Instant criadoEm) {
        this.id = Validar.obrigatorio(id, "id");
        this.criadoEm = Validar.obrigatorio(criadoEm, "criadoEm");
        this.ativo = ativo;
        aplicar(dados);
    }

    public static Passageiro cadastrar(DadosPassageiro dados, Instant agora) {
        return new Passageiro(UUID.randomUUID(), dados, true, agora);
    }

    public static Passageiro reconstituir(UUID id, DadosPassageiro dados, boolean ativo, Instant criadoEm) {
        return new Passageiro(id, dados, ativo, criadoEm);
    }

    public void atualizar(DadosPassageiro dados) {
        aplicar(dados);
    }

    public void desativar() {
        this.ativo = false;
    }

    public void reativar() {
        this.ativo = true;
    }

    public void garantirAtivo() {
        if (!ativo) {
            throw new RegraDeNegocioException("O passageiro %s está desativado.".formatted(nome));
        }
    }

    /**
     * Documentos são guardados só com letras e números, em maiúsculas:
     * "123.456.789-09" e "12345678909" são o mesmo documento (RN16).
     */
    public static String normalizarDocumento(String documento) {
        if (documento == null || documento.isBlank()) {
            return null;
        }
        String normalizado = documento.replaceAll("[^A-Za-z0-9]", "").toUpperCase(Locale.ROOT);
        if (normalizado.isEmpty()) {
            throw new RegraDeNegocioException("Documento inválido. Use letras e números.");
        }
        if (normalizado.length() > TAMANHO_MAXIMO_DOCUMENTO) {
            throw new RegraDeNegocioException(
                    "O documento aceita no máximo " + TAMANHO_MAXIMO_DOCUMENTO + " letras e números.");
        }
        return normalizado;
    }

    private void aplicar(DadosPassageiro dados) {
        Validar.obrigatorio(dados, "dados do passageiro");
        this.nome = Validar.textoObrigatorio(dados.nome(), "nome", 120);
        this.documento = normalizarDocumento(dados.documento());
        this.telefone = Validar.textoOpcional(dados.telefone(), "telefone", 20);
    }

    public UUID id() {
        return id;
    }

    public String nome() {
        return nome;
    }

    public String documento() {
        return documento;
    }

    public String telefone() {
        return telefone;
    }

    public boolean ativo() {
        return ativo;
    }

    public Instant criadoEm() {
        return criadoEm;
    }
}
