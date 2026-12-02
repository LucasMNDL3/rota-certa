package br.com.rotacerta.jornada.adaptador.persistencia;

import br.com.rotacerta.jornada.dominio.DadosJornada;
import br.com.rotacerta.jornada.dominio.Jornada;
import br.com.rotacerta.veiculo.dominio.TipoCombustivel;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "jornada")
class JornadaEntity {

    @Id
    private UUID id;

    @Column(name = "entregador_id", nullable = false)
    private UUID entregadorId;

    @Column(nullable = false)
    private LocalDate data;

    @Column(name = "veiculo_padrao_id")
    private UUID veiculoPadraoId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TipoCombustivel combustivel;

    @Column(name = "preco_litro", nullable = false, precision = 6, scale = 3)
    private BigDecimal precoLitro;

    @Column(length = 500)
    private String observacao;

    @Column(name = "criado_em", nullable = false)
    private Instant criadoEm;

    protected JornadaEntity() {
        // exigido pelo JPA
    }

    static JornadaEntity de(Jornada jornada) {
        JornadaEntity entity = new JornadaEntity();
        entity.id = jornada.id();
        entity.entregadorId = jornada.entregadorId();
        entity.data = jornada.data();
        entity.veiculoPadraoId = jornada.veiculoPadraoId();
        entity.combustivel = jornada.combustivel();
        entity.precoLitro = jornada.precoLitro();
        entity.observacao = jornada.observacao();
        entity.criadoEm = jornada.criadoEm();
        return entity;
    }

    Jornada paraDominio() {
        return Jornada.reconstituir(id, entregadorId,
                new DadosJornada(data, veiculoPadraoId, combustivel, precoLitro, observacao), criadoEm);
    }
}
