package br.com.rotacerta.corrida.dominio;

import br.com.rotacerta.compartilhado.dominio.RegraDeNegocioException;
import br.com.rotacerta.compartilhado.dominio.Validar;

/**
 * Origem ou destino de uma corrida. No modo manual pode ter só a descrição, sem coordenadas.
 */
public record Ponto(String endereco, Double latitude, Double longitude) {

    public Ponto {
        endereco = Validar.textoOpcional(endereco, "endereço", 300);
        if ((latitude == null) != (longitude == null)) {
            throw new RegraDeNegocioException("Latitude e longitude devem ser informadas juntas.");
        }
        if (endereco == null && latitude == null) {
            throw new RegraDeNegocioException("Um ponto precisa de endereço ou coordenadas.");
        }
    }

    /** Ponto descrito só por texto, ou {@code null} se o texto estiver vazio. */
    public static Ponto somenteEndereco(String endereco) {
        return endereco == null || endereco.isBlank() ? null : new Ponto(endereco, null, null);
    }

    public boolean temCoordenadas() {
        return latitude != null;
    }
}
