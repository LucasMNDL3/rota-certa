package br.com.rotacerta.veiculo.adaptador.persistencia;

import br.com.rotacerta.veiculo.dominio.DadosVeiculo;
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
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.hibernate.annotations.Fetch;
import org.hibernate.annotations.FetchMode;

@Entity
@Table(name = "veiculo")
class VeiculoEntity {

    @Id
    private UUID id;

    @Column(name = "entregador_id", nullable = false)
    private UUID entregadorId;

    @Column(nullable = false, length = 60)
    private String apelido;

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
    private boolean ativo;

    @Column(name = "criado_em", nullable = false)
    private Instant criadoEm;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "veiculo_consumo", joinColumns = @JoinColumn(name = "veiculo_id"))
    @MapKeyEnumerated(EnumType.STRING)
    @MapKeyColumn(name = "combustivel", length = 20)
    @Column(name = "km_por_litro", nullable = false, precision = 6, scale = 2)
    private Map<TipoCombustivel, BigDecimal> consumos = new HashMap<>();

    // Consulta separada (subselect) para não multiplicar linhas com o join dos consumos
    @ElementCollection(fetch = FetchType.EAGER)
    @Fetch(FetchMode.SUBSELECT)
    @CollectionTable(name = "veiculo_item_desgaste", joinColumns = @JoinColumn(name = "veiculo_id"))
    @OrderColumn(name = "posicao")
    private List<ItemDesgasteEmbeddable> itensDesgaste = new ArrayList<>();

    protected VeiculoEntity() {
        // exigido pelo JPA
    }

    static VeiculoEntity de(Veiculo veiculo) {
        VeiculoEntity entity = new VeiculoEntity();
        entity.id = veiculo.id();
        entity.entregadorId = veiculo.entregadorId();
        entity.apelido = veiculo.apelido();
        entity.tipo = veiculo.tipo();
        entity.marca = veiculo.marca();
        entity.modelo = veiculo.modelo();
        entity.ano = veiculo.ano();
        entity.placa = veiculo.placa();
        entity.ativo = veiculo.ativo();
        entity.criadoEm = veiculo.criadoEm();
        entity.consumos = new HashMap<>(veiculo.consumos());
        entity.itensDesgaste = new ArrayList<>(veiculo.itensDesgaste().stream().map(ItemDesgasteEmbeddable::de).toList());
        return entity;
    }

    Veiculo paraDominio() {
        DadosVeiculo dados = new DadosVeiculo(apelido, tipo, marca, modelo, ano, placa,
                consumos.isEmpty() ? Map.of() : new EnumMap<>(consumos),
                itensDesgaste.stream().map(ItemDesgasteEmbeddable::paraDominio).toList());
        return Veiculo.reconstituir(id, entregadorId, dados, ativo, criadoEm);
    }
}
