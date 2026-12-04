package br.com.rotacerta.motorista.adaptador.persistencia;

import br.com.rotacerta.motorista.dominio.Afastamento;
import br.com.rotacerta.motorista.dominio.DadosAfastamento;
import br.com.rotacerta.motorista.dominio.TipoAfastamento;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "afastamento")
class AfastamentoEntity {

    @Id
    private UUID id;

    @Column(name = "motorista_id", nullable = false)
    private UUID motoristaId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TipoAfastamento tipo;

    @Column(nullable = false)
    private LocalDate inicio;

    @Column(nullable = false)
    private LocalDate fim;

    @Column(length = 300)
    private String observacao;

    @Column(name = "criado_em", nullable = false)
    private Instant criadoEm;

    protected AfastamentoEntity() {
        // exigido pelo JPA
    }

    static AfastamentoEntity de(Afastamento afastamento) {
        AfastamentoEntity entity = new AfastamentoEntity();
        entity.id = afastamento.id();
        entity.motoristaId = afastamento.motoristaId();
        entity.tipo = afastamento.tipo();
        entity.inicio = afastamento.inicio();
        entity.fim = afastamento.fim();
        entity.observacao = afastamento.observacao();
        entity.criadoEm = afastamento.criadoEm();
        return entity;
    }

    Afastamento paraDominio() {
        return Afastamento.reconstituir(id, motoristaId, new DadosAfastamento(tipo, inicio, fim, observacao), criadoEm);
    }
}
