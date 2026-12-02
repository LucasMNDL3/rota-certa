package br.com.rotacerta.veiculo.adaptador.persistencia;

import br.com.rotacerta.veiculo.dominio.ItemDeDesgaste;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.math.BigDecimal;

/** Linha da tabela veiculo_item_desgaste. A ordem é guardada na coluna "posicao" (@OrderColumn). */
@Embeddable
class ItemDesgasteEmbeddable {

    @Column(nullable = false, length = 60)
    private String nome;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal custo;

    @Column(name = "durabilidade_km", nullable = false)
    private Integer durabilidadeKm;

    protected ItemDesgasteEmbeddable() {
        // exigido pelo JPA
    }

    static ItemDesgasteEmbeddable de(ItemDeDesgaste item) {
        ItemDesgasteEmbeddable embeddable = new ItemDesgasteEmbeddable();
        embeddable.nome = item.nome();
        embeddable.custo = item.custo();
        embeddable.durabilidadeKm = item.durabilidadeKm();
        return embeddable;
    }

    ItemDeDesgaste paraDominio() {
        return new ItemDeDesgaste(nome, custo, durabilidadeKm);
    }
}
