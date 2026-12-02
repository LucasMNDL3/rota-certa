package br.com.rotacerta.corrida.adaptador.persistencia;

import br.com.rotacerta.corrida.dominio.Corrida;
import br.com.rotacerta.corrida.dominio.CustoCombustivel;
import br.com.rotacerta.corrida.dominio.DetalhesCorrida;
import br.com.rotacerta.corrida.dominio.ModoDistancia;
import br.com.rotacerta.corrida.dominio.ParametrosDeCusto;
import br.com.rotacerta.corrida.dominio.Percurso;
import br.com.rotacerta.corrida.dominio.Ponto;
import br.com.rotacerta.veiculo.dominio.TipoCombustivel;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "corrida")
class CorridaEntity {

    @Id
    private UUID id;

    @Column(name = "entregador_id", nullable = false)
    private UUID entregadorId;

    @Column(name = "jornada_id", nullable = false)
    private UUID jornadaId;

    @Column(name = "veiculo_id", nullable = false)
    private UUID veiculoId;

    @Column(name = "origem_endereco", length = 300)
    private String origemEndereco;

    @Column(name = "origem_latitude")
    private Double origemLatitude;

    @Column(name = "origem_longitude")
    private Double origemLongitude;

    @Column(name = "destino_endereco", length = 300)
    private String destinoEndereco;

    @Column(name = "destino_latitude")
    private Double destinoLatitude;

    @Column(name = "destino_longitude")
    private Double destinoLongitude;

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

    @Column(nullable = false, precision = 8, scale = 3)
    private BigDecimal litros;

    @Column(name = "custo_combustivel", nullable = false, precision = 10, scale = 2)
    private BigDecimal custoCombustivel;

    @Column(name = "custo_desgaste_km", nullable = false, precision = 8, scale = 4)
    private BigDecimal custoDesgasteKm;

    @Column(name = "custo_desgaste", nullable = false, precision = 10, scale = 2)
    private BigDecimal custoDesgaste;

    @Column(name = "valor_recebido", precision = 10, scale = 2)
    private BigDecimal valorRecebido;

    @Column(length = 40)
    private String plataforma;

    @Column(length = 500)
    private String observacao;

    @Column(name = "registrada_em", nullable = false)
    private Instant registradaEm;

    protected CorridaEntity() {
        // exigido pelo JPA
    }

    static CorridaEntity de(Corrida corrida) {
        CorridaEntity entity = new CorridaEntity();
        entity.id = corrida.id();
        entity.entregadorId = corrida.entregadorId();
        entity.jornadaId = corrida.jornadaId();
        entity.veiculoId = corrida.veiculoId();

        Percurso percurso = corrida.percurso();
        if (percurso.origem() != null) {
            entity.origemEndereco = percurso.origem().endereco();
            entity.origemLatitude = percurso.origem().latitude();
            entity.origemLongitude = percurso.origem().longitude();
        }
        if (percurso.destino() != null) {
            entity.destinoEndereco = percurso.destino().endereco();
            entity.destinoLatitude = percurso.destino().latitude();
            entity.destinoLongitude = percurso.destino().longitude();
        }
        entity.distanciaKm = percurso.distanciaKm();
        entity.duracaoMinutos = percurso.duracaoMinutos();
        entity.modoDistancia = percurso.modo();

        entity.combustivel = corrida.parametros().combustivel();
        entity.precoLitro = corrida.parametros().precoLitro();
        entity.consumoKmPorLitro = corrida.parametros().consumoKmPorLitro();
        entity.litros = corrida.custo().litros();
        entity.custoCombustivel = corrida.custo().valor();
        entity.custoDesgasteKm = corrida.parametros().custoDesgastePorKm();
        entity.custoDesgaste = corrida.custoDesgaste();

        entity.valorRecebido = corrida.detalhes().valorRecebido();
        entity.plataforma = corrida.detalhes().plataforma();
        entity.observacao = corrida.detalhes().observacao();
        entity.registradaEm = corrida.registradaEm();
        return entity;
    }

    Corrida paraDominio() {
        Percurso percurso = new Percurso(
                ponto(origemEndereco, origemLatitude, origemLongitude),
                ponto(destinoEndereco, destinoLatitude, destinoLongitude),
                distanciaKm, duracaoMinutos, modoDistancia);
        return Corrida.reconstituir(id, entregadorId, jornadaId, veiculoId, percurso,
                new ParametrosDeCusto(combustivel, precoLitro, consumoKmPorLitro, custoDesgasteKm),
                new CustoCombustivel(litros, custoCombustivel),
                custoDesgaste,
                new DetalhesCorrida(valorRecebido, plataforma, observacao),
                registradaEm);
    }

    private static Ponto ponto(String endereco, Double latitude, Double longitude) {
        return endereco == null && latitude == null ? null : new Ponto(endereco, latitude, longitude);
    }
}
