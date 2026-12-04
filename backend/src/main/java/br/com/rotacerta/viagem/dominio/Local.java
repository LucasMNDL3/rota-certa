package br.com.rotacerta.viagem.dominio;

import br.com.rotacerta.compartilhado.dominio.RegraDeNegocioException;
import br.com.rotacerta.compartilhado.dominio.Validar;

/**
 * Local de saída ou destino de uma viagem: uma cidade, um endereço ou um ponto de referência.
 * As coordenadas existem quando o local foi encontrado no mapa; na distância manual, só o nome.
 */
public record Local(String endereco, Double latitude, Double longitude) {

    public Local {
        endereco = Validar.textoObrigatorio(endereco, "local", 300);
        if ((latitude == null) != (longitude == null)) {
            throw new RegraDeNegocioException("Latitude e longitude devem ser informadas juntas.");
        }
    }

    public static Local somenteNome(String endereco) {
        return new Local(endereco, null, null);
    }

    public boolean temCoordenadas() {
        return latitude != null;
    }

    /** Parte antes da primeira vírgula: "Anápolis, GO, Brasil" vira "Anápolis". */
    public String nomeCurto() {
        int virgula = endereco.indexOf(',');
        return virgula > 0 ? endereco.substring(0, virgula).strip() : endereco;
    }
}
