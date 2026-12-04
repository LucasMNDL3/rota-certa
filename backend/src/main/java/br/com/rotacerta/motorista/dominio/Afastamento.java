package br.com.rotacerta.motorista.dominio;

import br.com.rotacerta.compartilhado.dominio.Periodo;
import br.com.rotacerta.compartilhado.dominio.RegraDeNegocioException;
import br.com.rotacerta.compartilhado.dominio.Validar;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

/**
 * Período em que o motorista não pode ser escalado: férias, atestado, folga, licença ou outro motivo
 * (RF04, RN13). Conta em dias inteiros, do primeiro ao último dia, inclusive.
 */
public final class Afastamento {

    static final long DIAS_MAXIMOS = 366;
    private static final DateTimeFormatter DIA = DateTimeFormatter.ofPattern("dd/MM");

    private final UUID id;
    private final UUID motoristaId;
    private final Instant criadoEm;
    private TipoAfastamento tipo;
    private LocalDate inicio;
    private LocalDate fim;
    private String observacao;

    private Afastamento(UUID id, UUID motoristaId, DadosAfastamento dados, Instant criadoEm) {
        this.id = Validar.obrigatorio(id, "id");
        this.motoristaId = Validar.obrigatorio(motoristaId, "motorista");
        this.criadoEm = Validar.obrigatorio(criadoEm, "criadoEm");
        aplicar(dados);
    }

    public static Afastamento registrar(UUID motoristaId, DadosAfastamento dados, Instant agora) {
        return new Afastamento(UUID.randomUUID(), motoristaId, dados, agora);
    }

    public static Afastamento reconstituir(UUID id, UUID motoristaId, DadosAfastamento dados, Instant criadoEm) {
        return new Afastamento(id, motoristaId, dados, criadoEm);
    }

    public void atualizar(DadosAfastamento dados) {
        aplicar(dados);
    }

    /** O afastamento como intervalo de tempo, da 00:00 do primeiro dia à 00:00 do dia seguinte ao último. */
    public Periodo periodo(ZoneId fuso) {
        return Periodo.dosDias(inicio, fim, fuso);
    }

    public boolean cruzaCom(LocalDate outroInicio, LocalDate outroFim) {
        return !inicio.isAfter(outroFim) && !outroInicio.isAfter(fim);
    }

    /** Texto para mensagens: "férias de 10/12 a 20/12" ou "folga em 10/12". */
    public String descrever() {
        if (inicio.equals(fim)) {
            return "%s em %s".formatted(tipo.descricao(), DIA.format(inicio));
        }
        return "%s de %s a %s".formatted(tipo.descricao(), DIA.format(inicio), DIA.format(fim));
    }

    private void aplicar(DadosAfastamento dados) {
        Validar.obrigatorio(dados, "dados do afastamento");
        TipoAfastamento novoTipo = Validar.obrigatorio(dados.tipo(), "tipo");
        LocalDate novoInicio = Validar.obrigatorio(dados.inicio(), "início");
        LocalDate novoFim = Validar.obrigatorio(dados.fim(), "fim");
        String novaObservacao = Validar.textoOpcional(dados.observacao(), "observação", 300);

        if (novoFim.isBefore(novoInicio)) {
            throw new RegraDeNegocioException("O último dia do afastamento deve ser igual ou posterior ao primeiro.");
        }
        if (ChronoUnit.DAYS.between(novoInicio, novoFim) + 1 > DIAS_MAXIMOS) {
            throw new RegraDeNegocioException("Um afastamento pode ter no máximo " + DIAS_MAXIMOS + " dias.");
        }
        if (novoTipo == TipoAfastamento.OUTRO && novaObservacao == null) {
            throw new RegraDeNegocioException("Descreva o motivo quando o afastamento for \"Outro\".");
        }
        this.tipo = novoTipo;
        this.inicio = novoInicio;
        this.fim = novoFim;
        this.observacao = novaObservacao;
    }

    public UUID id() {
        return id;
    }

    public UUID motoristaId() {
        return motoristaId;
    }

    public TipoAfastamento tipo() {
        return tipo;
    }

    public LocalDate inicio() {
        return inicio;
    }

    public LocalDate fim() {
        return fim;
    }

    public String observacao() {
        return observacao;
    }

    public Instant criadoEm() {
        return criadoEm;
    }
}
