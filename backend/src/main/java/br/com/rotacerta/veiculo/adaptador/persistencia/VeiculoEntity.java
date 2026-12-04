package br.com.rotacerta.veiculo.adaptador.persistencia;

import br.com.rotacerta.veiculo.dominio.CategoriaCnh;
import br.com.rotacerta.veiculo.dominio.DadosVeiculo;
import br.com.rotacerta.veiculo.dominio.Indisponibilidade;
import br.com.rotacerta.veiculo.dominio.MotivoIndisponibilidade;
import br.com.rotacerta.veiculo.dominio.TipoCombustivel;
import br.com.rotacerta.veiculo.dominio.TipoVeiculo;
import br.com.rotacerta.veiculo.dominio.Veiculo;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.MapKeyColumn;
import jakarta.persistence.MapKeyEnumerated;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Entity
@Table(name = "veiculo")
class VeiculoEntity {

    @Id
    private UUID id;

    @Column(nullable = false, length = 20, unique = true)
    private String prefixo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TipoVeiculo tipo;

    @Column(length = 60)
    private String marca;

    @Column(length = 60)
    private String modelo;

    private Integer ano;

    @Column(length = 7)
    private String placa;

    @Column(nullable = false)
    private int lugares;

    @Enumerated(EnumType.STRING)
    @Column(name = "cnh_categoria", nullable = false, length = 2)
    private CategoriaCnh categoriaCnh;

    @Column(nullable = false)
    private boolean ativo;

    /** Em uso fora da agenda ou em manutenção (RN30); os três campos ficam nulos quando o veículo está liberado. */
    @Enumerated(EnumType.STRING)
    @Column(name = "indisponivel_motivo", length = 20)
    private MotivoIndisponibilidade indisponivelMotivo;

    @Column(name = "indisponivel_desde")
    private Instant indisponivelDesde;

    @Column(name = "indisponivel_ate")
    private Instant indisponivelAte;

    @Column(name = "criado_em", nullable = false)
    private Instant criadoEm;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "veiculo_consumo", joinColumns = @JoinColumn(name = "veiculo_id"))
    @MapKeyEnumerated(EnumType.STRING)
    @MapKeyColumn(name = "combustivel", length = 20)
    @Column(name = "km_por_litro", nullable = false, precision = 6, scale = 2)
    private Map<TipoCombustivel, BigDecimal> consumos = new HashMap<>();

    protected VeiculoEntity() {
        // exigido pelo JPA
    }

    static VeiculoEntity de(Veiculo veiculo) {
        VeiculoEntity entity = new VeiculoEntity();
        entity.id = veiculo.id();
        entity.prefixo = veiculo.prefixo();
        entity.tipo = veiculo.tipo();
        entity.marca = veiculo.marca();
        entity.modelo = veiculo.modelo();
        entity.ano = veiculo.ano();
        entity.placa = veiculo.placa();
        entity.lugares = veiculo.lugares();
        entity.categoriaCnh = veiculo.categoriaCnh();
        entity.ativo = veiculo.ativo();
        veiculo.indisponibilidade().ifPresent(marcada -> {
            entity.indisponivelMotivo = marcada.motivo();
            entity.indisponivelDesde = marcada.desde();
            entity.indisponivelAte = marcada.ate();
        });
        entity.criadoEm = veiculo.criadoEm();
        entity.consumos = new HashMap<>(veiculo.consumos());
        return entity;
    }

    Veiculo paraDominio() {
        DadosVeiculo dados = new DadosVeiculo(prefixo, tipo, marca, modelo, ano, placa, lugares, categoriaCnh,
                consumos.isEmpty() ? Map.of() : new EnumMap<>(consumos));
        Indisponibilidade indisponibilidade = indisponivelMotivo == null ? null
                : new Indisponibilidade(indisponivelMotivo, indisponivelDesde, indisponivelAte);
        return Veiculo.reconstituir(id, dados, ativo, indisponibilidade, criadoEm);
    }
}
