package br.com.rotacerta.passageiro.adaptador.persistencia;

import br.com.rotacerta.passageiro.dominio.DadosPassageiro;
import br.com.rotacerta.passageiro.dominio.Passageiro;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "passageiro")
class PassageiroEntity {

    @Id
    private UUID id;

    @Column(nullable = false, length = 120)
    private String nome;

    @Column(length = 20)
    private String documento;

    @Column(length = 20)
    private String telefone;

    @Column(nullable = false)
    private boolean ativo;

    @Column(name = "criado_em", nullable = false)
    private Instant criadoEm;

    protected PassageiroEntity() {
        // exigido pelo JPA
    }

    static PassageiroEntity de(Passageiro passageiro) {
        PassageiroEntity entity = new PassageiroEntity();
        entity.id = passageiro.id();
        entity.nome = passageiro.nome();
        entity.documento = passageiro.documento();
        entity.telefone = passageiro.telefone();
        entity.ativo = passageiro.ativo();
        entity.criadoEm = passageiro.criadoEm();
        return entity;
    }

    Passageiro paraDominio() {
        return Passageiro.reconstituir(id, new DadosPassageiro(nome, documento, telefone), ativo, criadoEm);
    }
}
