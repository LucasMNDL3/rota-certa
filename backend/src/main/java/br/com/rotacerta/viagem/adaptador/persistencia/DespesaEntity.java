package br.com.rotacerta.viagem.adaptador.persistencia;

import br.com.rotacerta.viagem.dominio.CategoriaDespesa;
import br.com.rotacerta.viagem.dominio.DadosDespesa;
import br.com.rotacerta.viagem.dominio.Despesa;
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

    @Column(name = "viagem_id", nullable = false)
    private UUID viagemId;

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
        entity.viagemId = despesa.viagemId();
        entity.categoria = despesa.categoria();
        entity.descricao = despesa.descricao();
        entity.valor = despesa.valor();
        entity.registradaEm = despesa.registradaEm();
        return entity;
    }

    Despesa paraDominio() {
        return Despesa.reconstituir(id, viagemId, new DadosDespesa(categoria, descricao, valor), registradaEm);
    }
}
