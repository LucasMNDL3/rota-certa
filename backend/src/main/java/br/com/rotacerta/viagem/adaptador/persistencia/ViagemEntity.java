package br.com.rotacerta.viagem.adaptador.persistencia;

import br.com.rotacerta.veiculo.dominio.TipoCombustivel;
import br.com.rotacerta.viagem.dominio.CustoCombustivel;
import br.com.rotacerta.viagem.dominio.DadosViagem;
import br.com.rotacerta.viagem.dominio.Local;
import br.com.rotacerta.viagem.dominio.ModoDistancia;
import br.com.rotacerta.viagem.dominio.ParametrosDeCusto;
import br.com.rotacerta.viagem.dominio.Percurso;
import br.com.rotacerta.viagem.dominio.Viagem;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.hibernate.annotations.Fetch;
import org.hibernate.annotations.FetchMode;

/**
 * Viagem persistida. O banco garante, com restrições de exclusão, que um veículo ou um motorista
 * não tenha duas viagens válidas no mesmo horário (ver V4__gestao_de_frota.sql e ADR 0011).
 */
@Entity
@Table(name = "viagem")
class ViagemEntity {

    @Id
    private UUID id;

    @Column(name = "veiculo_id", nullable = false)
    private UUID veiculoId;

    @Column(name = "motorista_id", nullable = false)
    private UUID motoristaId;

    @Column(nullable = false)
    private Instant saida;

    @Column(nullable = false)
    private Instant retorno;

    @Column(name = "origem_endereco", nullable = false, length = 300)
    private String origemEndereco;

    @Column(name = "origem_latitude")
    private Double origemLatitude;

    @Column(name = "origem_longitude")
    private Double origemLongitude;

    @Column(name = "retorna_a_origem", nullable = false)
    private boolean retornaAOrigem;

    @ElementCollection(fetch = FetchType.EAGER)
    @Fetch(FetchMode.SUBSELECT)
    @CollectionTable(name = "viagem_destino", joinColumns = @JoinColumn(name = "viagem_id"))
    @OrderColumn(name = "ordem")
    private List<LocalEmbeddable> destinos = new ArrayList<>();

    @ElementCollection(fetch = FetchType.EAGER)
    @Fetch(FetchMode.SUBSELECT)
    @CollectionTable(name = "viagem_passageiro", joinColumns = @JoinColumn(name = "viagem_id"))
    @Column(name = "passageiro_id", nullable = false)
    private Set<UUID> passageiroIds = new LinkedHashSet<>();

    @Column(name = "distancia_km", nullable = false, precision = 8, scale = 2)
    private BigDecimal distanciaKm;

    @Column(name = "duracao_minutos")
    private Integer duracaoMinutos;

    @Enumerated(EnumType.STRING)
    @Column(name = "modo_distancia", nullable = false, length = 20)
    private ModoDistancia modoDistancia;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TipoCombustivel combustivel;

    @Column(name = "preco_litro", nullable = false, precision = 6, scale = 3)
    private BigDecimal precoLitro;

    @Column(name = "consumo_km_por_litro", nullable = false, precision = 6, scale = 2)
    private BigDecimal consumoKmPorLitro;

    @Column(name = "custo_desgaste_km", nullable = false, precision = 8, scale = 4)
    private BigDecimal custoDesgasteKm;

    @Column(nullable = false, precision = 9, scale = 3)
    private BigDecimal litros;

    @Column(name = "custo_combustivel", nullable = false, precision = 10, scale = 2)
    private BigDecimal custoCombustivel;

    @Column(name = "custo_desgaste", nullable = false, precision = 10, scale = 2)
    private BigDecimal custoDesgaste;

    @Column(length = 500)
    private String observacao;

    /** Número do documento que autoriza a viagem; único quando informado (RN29). */
    @Column(length = 20)
    private String portaria;

    @Column(nullable = false)
    private boolean cancelada;

    @Column(name = "motivo_cancelamento", length = 300)
    private String motivoCancelamento;

    @Column(name = "cancelada_em")
    private Instant canceladaEm;

    @Column(name = "criada_em", nullable = false)
    private Instant criadaEm;

    protected ViagemEntity() {
        // exigido pelo JPA
    }

    static ViagemEntity de(Viagem viagem) {
        ViagemEntity entity = new ViagemEntity();
        entity.id = viagem.id();
        entity.veiculoId = viagem.veiculoId();
        entity.motoristaId = viagem.motoristaId();
        entity.saida = viagem.saida();
        entity.retorno = viagem.retorno();

        Percurso percurso = viagem.percurso();
        entity.origemEndereco = percurso.origem().endereco();
        entity.origemLatitude = percurso.origem().latitude();
        entity.origemLongitude = percurso.origem().longitude();
        entity.retornaAOrigem = percurso.retornaAOrigem();
        entity.destinos = new ArrayList<>(percurso.destinos().stream().map(LocalEmbeddable::de).toList());
        entity.passageiroIds = new LinkedHashSet<>(viagem.passageiroIds());
        entity.distanciaKm = percurso.distanciaKm();
        entity.duracaoMinutos = percurso.duracaoMinutos();
        entity.modoDistancia = percurso.modo();

        ParametrosDeCusto parametros = viagem.parametros();
        entity.combustivel = parametros.combustivel();
        entity.precoLitro = parametros.precoLitro();
        entity.consumoKmPorLitro = parametros.consumoKmPorLitro();
        entity.custoDesgasteKm = parametros.custoDesgastePorKm();
        entity.litros = viagem.custoCombustivel().litros();
        entity.custoCombustivel = viagem.custoCombustivel().valor();
        entity.custoDesgaste = viagem.custoDesgaste();

        entity.observacao = viagem.observacao();
        entity.portaria = viagem.portaria();
        entity.cancelada = viagem.cancelada();
        entity.motivoCancelamento = viagem.motivoCancelamento();
        entity.canceladaEm = viagem.canceladaEm();
        entity.criadaEm = viagem.criadaEm();
        return entity;
    }

    Viagem paraDominio() {
        Local origem = new Local(origemEndereco, origemLatitude, origemLongitude);
        Percurso percurso = new Percurso(origem, destinos.stream().map(LocalEmbeddable::paraDominio).toList(),
                retornaAOrigem, distanciaKm, duracaoMinutos, modoDistancia);
        DadosViagem dados = new DadosViagem(veiculoId, motoristaId, List.copyOf(passageiroIds), saida, retorno,
                observacao, portaria);
        ParametrosDeCusto parametros = new ParametrosDeCusto(combustivel, precoLitro, consumoKmPorLitro,
                custoDesgasteKm);
        return Viagem.reconstituir(id, dados, percurso, parametros, new CustoCombustivel(litros, custoCombustivel),
                custoDesgaste, cancelada, motivoCancelamento, canceladaEm, criadaEm);
    }
}
