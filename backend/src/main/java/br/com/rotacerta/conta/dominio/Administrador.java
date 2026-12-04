package br.com.rotacerta.conta.dominio;

import br.com.rotacerta.compartilhado.dominio.RegraDeNegocioException;
import br.com.rotacerta.compartilhado.dominio.Validar;
import java.time.Instant;
import java.util.Locale;
import java.util.UUID;

/**
 * Administrador do sistema: a pessoa que organiza a agenda, as viagens, os motoristas e os passageiros.
 * Existe um único administrador, definido pelas variáveis de ambiente (RN01, ADR 0012).
 */
public final class Administrador {

    private final UUID id;
    private final String nome;
    private final String email;
    private final String senhaHash;
    private final Instant criadoEm;

    private Administrador(UUID id, String nome, String email, String senhaHash, Instant criadoEm) {
        this.id = Validar.obrigatorio(id, "id");
        this.nome = Validar.textoObrigatorio(nome, "nome", 120);
        this.email = validarEmail(email);
        this.senhaHash = Validar.textoObrigatorio(senhaHash, "senha", 100);
        this.criadoEm = Validar.obrigatorio(criadoEm, "criadoEm");
    }

    public static Administrador novo(String nome, String email, String senhaHash, Instant agora) {
        return new Administrador(UUID.randomUUID(), nome, email, senhaHash, agora);
    }

    /** Recria um administrador já persistido. Usado apenas pelos adaptadores de persistência. */
    public static Administrador reconstituir(UUID id, String nome, String email, String senhaHash, Instant criadoEm) {
        return new Administrador(id, nome, email, senhaHash, criadoEm);
    }

    /** O mesmo administrador com nome e senha novos (vindos da configuração). */
    public Administrador comCredenciais(String novoNome, String novoSenhaHash) {
        return new Administrador(id, novoNome, email, novoSenhaHash, criadoEm);
    }

    /** E-mails são comparados sem diferenciar maiúsculas e minúsculas. */
    public static String normalizarEmail(String email) {
        return email == null ? null : email.strip().toLowerCase(Locale.ROOT);
    }

    private static String validarEmail(String email) {
        String normalizado = Validar.textoObrigatorio(normalizarEmail(email), "e-mail", 160);
        int arroba = normalizado.indexOf('@');
        if (arroba < 1 || arroba == normalizado.length() - 1) {
            throw new RegraDeNegocioException("Informe um e-mail válido.");
        }
        return normalizado;
    }

    public UUID id() {
        return id;
    }

    public String nome() {
        return nome;
    }

    public String email() {
        return email;
    }

    public String senhaHash() {
        return senhaHash;
    }

    public Instant criadoEm() {
        return criadoEm;
    }
}
