package br.com.rotacerta.motorista.adaptador.persistencia;

import br.com.rotacerta.motorista.dominio.DadosMotorista;
import br.com.rotacerta.motorista.dominio.Motorista;
import br.com.rotacerta.veiculo.dominio.CategoriaCnh;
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
@Table(name = "motorista")
class MotoristaEntity {

    @Id
    private UUID id;

    @Column(nullable = false, length = 120)
    private String nome;

    @Column(length = 20)
    private String telefone;

    @Enumerated(EnumType.STRING)
    @Column(name = "cnh_categoria", nullable = false, length = 2)
    private CategoriaCnh categoriaCnh;

    @Column(name = "cnh_validade", nullable = false)
    private LocalDate validadeCnh;

    @Column(nullable = false)
    private boolean ativo;

    @Column(name = "veiculo_preferido_id")
    private UUID veiculoPreferidoId;

    @Column(name = "criado_em", nullable = false)
    private Instant criadoEm;

    protected MotoristaEntity() {
        // exigido pelo JPA
    }

    static MotoristaEntity de(Motorista motorista) {
        MotoristaEntity entity = new MotoristaEntity();
        entity.id = motorista.id();
        entity.nome = motorista.nome();
        entity.telefone = motorista.telefone();
        entity.categoriaCnh = motorista.categoriaCnh();
        entity.validadeCnh = motorista.validadeCnh();
        entity.ativo = motorista.ativo();
        entity.veiculoPreferidoId = motorista.veiculoPreferidoId().orElse(null);
        entity.criadoEm = motorista.criadoEm();
        return entity;
    }

    Motorista paraDominio() {
        return Motorista.reconstituir(id, new DadosMotorista(nome, telefone, categoriaCnh, validadeCnh), ativo,
                veiculoPreferidoId, criadoEm);
    }
}
