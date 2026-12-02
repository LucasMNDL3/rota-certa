package br.com.rotacerta.despesa.adaptador.persistencia;

import br.com.rotacerta.despesa.dominio.CategoriaDespesa;
import br.com.rotacerta.despesa.dominio.DadosDespesa;
import br.com.rotacerta.despesa.dominio.Despesa;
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
@Table(name = "despesa")
class DespesaEntity {

    @Id
    private UUID id;

    @Column(name = "entregador_id", nullable = false)
    private UUID entregadorId;

    @Column(name = "jornada_id", nullable = false)
    private UUID jornadaId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private CategoriaDespesa categoria;

    @Column(length = 200)
    private String descricao;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal valor;

    @Column(name = "registrada_em", nullable = false)
    private Instant registradaEm;

    protected DespesaEntity() {
        // exigido pelo JPA
    }

    static DespesaEntity de(Despesa despesa) {
        DespesaEntity entity = new DespesaEntity();
        entity.id = despesa.id();
        entity.entregadorId = despesa.entregadorId();
        entity.jornadaId = despesa.jornadaId();
        entity.categoria = despesa.categoria();
        entity.descricao = despesa.descricao();
        entity.valor = despesa.valor();
        entity.registradaEm = despesa.registradaEm();
        return entity;
    }

    Despesa paraDominio() {
        return Despesa.reconstituir(id, entregadorId, jornadaId, new DadosDespesa(categoria, descricao, valor),
                registradaEm);
    }
}
