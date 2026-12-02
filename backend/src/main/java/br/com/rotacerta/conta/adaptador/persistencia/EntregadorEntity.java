package br.com.rotacerta.conta.adaptador.persistencia;

import br.com.rotacerta.conta.dominio.Entregador;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "entregador")
class EntregadorEntity {

    @Id
    private UUID id;

    @Column(nullable = false, length = 120)
    private String nome;

    @Column(nullable = false, length = 160, unique = true)
    private String email;

    @Column(name = "senha_hash", nullable = false, length = 100)
    private String senhaHash;

    @Column(name = "criado_em", nullable = false)
    private Instant criadoEm;

    protected EntregadorEntity() {
        // exigido pelo JPA
    }

    static EntregadorEntity de(Entregador entregador) {
        EntregadorEntity entity = new EntregadorEntity();
        entity.id = entregador.id();
        entity.nome = entregador.nome();
        entity.email = entregador.email();
        entity.senhaHash = entregador.senhaHash();
        entity.criadoEm = entregador.criadoEm();
        return entity;
    }

    Entregador paraDominio() {
        return Entregador.reconstituir(id, nome, email, senhaHash, criadoEm);
    }
}
