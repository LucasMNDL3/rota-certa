package br.com.rotacerta.corrida.dominio;

import br.com.rotacerta.compartilhado.dominio.RegraDeNegocioException;
import br.com.rotacerta.compartilhado.dominio.Validar;
import java.math.BigDecimal;

/**
 * O caminho percorrido na corrida.
 *
 * @param origem         opcional no modo manual
 * @param destino        opcional no modo manual
 * @param distanciaKm    maior que zero e no máximo 2.000 km (RN14), com 2 casas decimais
 * @param duracaoMinutos estimativa do provedor de mapas; nula no modo manual
 */
public record Percurso(Ponto origem, Ponto destino, BigDecimal distanciaKm, Integer duracaoMinutos,
                       ModoDistancia modo) {

    static final BigDecimal DISTANCIA_MAXIMA_KM = new BigDecimal("2000");

    public Percurso {
        Validar.obrigatorio(modo, "modo da distância");
        distanciaKm = Validar.positivo(distanciaKm, "distância", DISTANCIA_MAXIMA_KM, 2);
        if (duracaoMinutos != null && duracaoMinutos < 0) {
            throw new RegraDeNegocioException("A duração não pode ser negativa.");
        }
        if (modo == ModoDistancia.ROTA_CALCULADA
                && (origem == null || destino == null || !origem.temCoordenadas() || !destino.temCoordenadas())) {
            throw new RegraDeNegocioException("Uma rota calculada precisa de origem e destino com coordenadas.");
        }
    }

    public static Percurso manual(String origem, String destino, BigDecimal distanciaKm) {
        return new Percurso(Ponto.somenteEndereco(origem), Ponto.somenteEndereco(destino), distanciaKm, null,
                ModoDistancia.MANUAL);
    }
}
