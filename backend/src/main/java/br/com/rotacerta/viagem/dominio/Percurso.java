package br.com.rotacerta.viagem.dominio;

import br.com.rotacerta.compartilhado.dominio.RegraDeNegocioException;
import br.com.rotacerta.compartilhado.dominio.Validar;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * O caminho da viagem: local de saída, destinos na ordem em que serão visitados e, se for o caso,
 * a volta ao local de saída.
 *
 * @param distanciaKm    distância total, maior que zero e no máximo 20.000 km (RN17), com 2 casas
 * @param duracaoMinutos tempo ao volante estimado pelo mapa; nulo na distância manual
 */
public record Percurso(Local origem, List<Local> destinos, boolean retornaAOrigem, BigDecimal distanciaKm,
                       Integer duracaoMinutos, ModoDistancia modo) {

    static final BigDecimal DISTANCIA_MAXIMA_KM = new BigDecimal("20000");
    static final int MAXIMO_DESTINOS = 10;

    public Percurso {
        Validar.obrigatorio(origem, "local de saída");
        Validar.obrigatorio(modo, "modo da distância");
        if (destinos == null || destinos.isEmpty() || destinos.stream().anyMatch(Objects::isNull)) {
            throw new RegraDeNegocioException("Informe pelo menos um destino.");
        }
        if (destinos.size() > MAXIMO_DESTINOS) {
            throw new RegraDeNegocioException("Uma viagem tem no máximo " + MAXIMO_DESTINOS + " destinos.");
        }
        destinos = List.copyOf(destinos);
        distanciaKm = Validar.positivo(distanciaKm, "distância", DISTANCIA_MAXIMA_KM, 2);
        if (duracaoMinutos != null && duracaoMinutos < 0) {
            throw new RegraDeNegocioException("A duração não pode ser negativa.");
        }
        if (modo == ModoDistancia.ROTA_CALCULADA
                && (!origem.temCoordenadas() || destinos.stream().anyMatch(destino -> !destino.temCoordenadas()))) {
            throw new RegraDeNegocioException("Uma rota calculada precisa de coordenadas em todos os locais.");
        }
    }

    public static Percurso manual(String origem, List<String> destinos, boolean retornaAOrigem,
                                  BigDecimal distanciaKm) {
        List<Local> locais = destinos == null ? List.of() : destinos.stream()
                .filter(destino -> destino != null && !destino.isBlank())
                .map(Local::somenteNome)
                .toList();
        return new Percurso(Local.somenteNome(origem), locais, retornaAOrigem, distanciaKm, null,
                ModoDistancia.MANUAL);
    }

    /** Saída seguida dos destinos, como textos. */
    public List<String> enderecos() {
        List<String> enderecos = new ArrayList<>();
        enderecos.add(origem.endereco());
        destinos.forEach(destino -> enderecos.add(destino.endereco()));
        return enderecos;
    }

    /** "Anápolis, Pirenópolis": nomes curtos dos destinos, para mensagens e listas. */
    public String descreverDestinos() {
        return destinos.stream().map(Local::nomeCurto).collect(Collectors.joining(", "));
    }
}
