package br.com.rotacerta.conta.adaptador.persistencia;

import br.com.rotacerta.conta.dominio.Administrador;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "administrador")
class AdministradorEntity {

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

    protected AdministradorEntity() {
        // exigido pelo JPA
    }

    static AdministradorEntity de(Administrador administrador) {
        AdministradorEntity entity = new AdministradorEntity();
        entity.id = administrador.id();
        entity.nome = administrador.nome();
        entity.email = administrador.email();
        entity.senhaHash = administrador.senhaHash();
        entity.criadoEm = administrador.criadoEm();
        return entity;
    }

    Administrador paraDominio() {
        return Administrador.reconstituir(id, nome, email, senhaHash, criadoEm);
    }
}
