package br.com.rotacerta.motorista.dominio;

import br.com.rotacerta.compartilhado.dominio.RegraDeNegocioException;
import br.com.rotacerta.compartilhado.dominio.Validar;
import br.com.rotacerta.veiculo.dominio.CategoriaCnh;
import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Optional;
import java.util.UUID;

/** Motorista da frota. Não tem login: quem organiza a escala é o administrador (RN01). */
public final class Motorista {

    private static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final UUID id;
    private final Instant criadoEm;
    private String nome;
    private String telefone;
    private CategoriaCnh categoriaCnh;
    private LocalDate validadeCnh;
    private boolean ativo;
    private UUID veiculoPreferidoId;

    private Motorista(UUID id, DadosMotorista dados, boolean ativo, Instant criadoEm) {
        this.id = Validar.obrigatorio(id, "id");
        this.criadoEm = Validar.obrigatorio(criadoEm, "criadoEm");
        this.ativo = ativo;
        aplicar(dados);
    }

    public static Motorista cadastrar(DadosMotorista dados, Instant agora) {
        return new Motorista(UUID.randomUUID(), dados, true, agora);
    }

    public static Motorista reconstituir(UUID id, DadosMotorista dados, boolean ativo, Instant criadoEm) {
        return reconstituir(id, dados, ativo, null, criadoEm);
    }

    /** @param veiculoPreferidoId veículo que o motorista costuma usar, ou {@code null} */
    public static Motorista reconstituir(UUID id, DadosMotorista dados, boolean ativo, UUID veiculoPreferidoId,
                                         Instant criadoEm) {
        Motorista motorista = new Motorista(id, dados, ativo, criadoEm);
        motorista.veiculoPreferidoId = veiculoPreferidoId;
        return motorista;
    }

    /**
     * Veículo que o motorista costuma usar, sugerido ao agendar (RN33). É só uma preferência:
     * não reserva o veículo nem impede outro motorista de usá-lo. {@code null} tira a preferência.
     */
    public void preferirVeiculo(UUID veiculoId) {
        this.veiculoPreferidoId = veiculoId;
    }

    public void atualizar(DadosMotorista dados) {
        aplicar(dados);
    }

    /** Motoristas não são apagados porque viagens antigas fazem referência a eles. Desativado, sai da escala. */
    public void desativar() {
        this.ativo = false;
    }

    public void reativar() {
        this.ativo = true;
    }

    public void garantirAtivo() {
        if (!ativo) {
            throw new RegraDeNegocioException("O motorista %s está desativado.".formatted(nome));
        }
    }

    /**
     * A CNH precisa cobrir a categoria exigida pelo veículo (RN11) e valer até o último dia da viagem (RN12).
     *
     * @param prefixoVeiculo usado só na mensagem de erro
     */
    public void garantirHabilitadoPara(CategoriaCnh exigida, String prefixoVeiculo, LocalDate ultimoDiaDaViagem) {
        if (!categoriaCnh.cobre(exigida)) {
            throw new RegraDeNegocioException("%s tem CNH categoria %s e o veículo %s exige categoria %s."
                    .formatted(nome, categoriaCnh, prefixoVeiculo, exigida));
        }
        if (validadeCnh.isBefore(ultimoDiaDaViagem)) {
            throw new RegraDeNegocioException("A CNH de %s vence em %s, antes do fim da viagem."
                    .formatted(nome, DATA.format(validadeCnh)));
        }
    }

    private void aplicar(DadosMotorista dados) {
        Validar.obrigatorio(dados, "dados do motorista");
        this.nome = Validar.textoObrigatorio(dados.nome(), "nome", 120);
        this.telefone = Validar.textoOpcional(dados.telefone(), "telefone", 20);
        this.categoriaCnh = Validar.obrigatorio(dados.categoriaCnh(), "categoria da CNH");
        this.validadeCnh = Validar.obrigatorio(dados.validadeCnh(), "validade da CNH");
    }

    public UUID id() {
        return id;
    }

    public String nome() {
        return nome;
    }

    public String telefone() {
        return telefone;
    }

    public CategoriaCnh categoriaCnh() {
        return categoriaCnh;
    }

    public LocalDate validadeCnh() {
        return validadeCnh;
    }

    public boolean ativo() {
        return ativo;
    }

    public Optional<UUID> veiculoPreferidoId() {
        return Optional.ofNullable(veiculoPreferidoId);
    }

    public Instant criadoEm() {
        return criadoEm;
    }
}
