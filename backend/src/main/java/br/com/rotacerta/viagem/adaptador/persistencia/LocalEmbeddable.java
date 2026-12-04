package br.com.rotacerta.viagem.adaptador.persistencia;

import br.com.rotacerta.viagem.dominio.Local;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

@Embeddable
class LocalEmbeddable {

    @Column(name = "endereco", nullable = false, length = 300)
    private String endereco;

    @Column(name = "latitude")
    private Double latitude;

    @Column(name = "longitude")
    private Double longitude;

    protected LocalEmbeddable() {
        // exigido pelo JPA
    }

    static LocalEmbeddable de(Local local) {
        LocalEmbeddable embeddable = new LocalEmbeddable();
        embeddable.endereco = local.endereco();
        embeddable.latitude = local.latitude();
        embeddable.longitude = local.longitude();
        return embeddable;
    }

    Local paraDominio() {
        return new Local(endereco, latitude, longitude);
    }
}
