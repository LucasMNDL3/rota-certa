package br.com.rotacerta.mapa.adaptador.simulado;

import br.com.rotacerta.mapa.aplicacao.porta.ProvedorDeMapas;
import br.com.rotacerta.mapa.dominio.Coordenada;
import br.com.rotacerta.mapa.dominio.LocalEncontrado;
import br.com.rotacerta.mapa.dominio.PerfilDeRota;
import br.com.rotacerta.mapa.dominio.Trecho;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * Provedor de mapas fictício para desenvolvimento, testes e demonstração sem chave de API.
 *
 * <p>Cada texto vira uma coordenada determinística a até ~10 km do ponto de foco (o mesmo texto
 * sempre gera o mesmo ponto). A distância é a linha reta multiplicada por um fator de tortuosidade,
 * que aproxima o desvio das ruas. <b>Não usar em produção.</b>
 */
public class ProvedorDeMapasSimulado implements ProvedorDeMapas {

    static final double FATOR_TORTUOSIDADE = 1.3;
    static final double VELOCIDADE_MEDIA_KMH = 25;
    private static final double RAIO_GRAUS = 0.09;
    private static final String MARCADOR = " (simulado)";

    private final Coordenada foco;

    public ProvedorDeMapasSimulado(Coordenada foco) {
        this.foco = foco;
    }

    @Override
    public String nome() {
        return "Simulado";
    }

    @Override
    public boolean simulado() {
        return true;
    }

    @Override
    public Optional<LocalEncontrado> geocodificar(String endereco) {
        return Optional.of(new LocalEncontrado(endereco + MARCADOR, coordenadaPara(endereco)));
    }

    @Override
    public List<LocalEncontrado> sugerir(String texto, int limite) {
        return Stream.of(" - Centro", " - Zona Norte", " - Zona Sul", " - Zona Leste", " - Zona Oeste")
                .limit(limite)
                .map(sufixo -> texto + sufixo)
                .map(endereco -> new LocalEncontrado(endereco + MARCADOR, coordenadaPara(endereco)))
                .toList();
    }

    @Override
    public Trecho rotear(List<Coordenada> pontos, PerfilDeRota perfil) {
        double metros = 0;
        for (int i = 1; i < pontos.size(); i++) {
            metros += pontos.get(i - 1).distanciaEmLinhaRetaMetros(pontos.get(i)) * FATOR_TORTUOSIDADE;
        }
        double segundos = metros / (VELOCIDADE_MEDIA_KMH / 3.6);
        return new Trecho(metros, segundos);
    }

    private Coordenada coordenadaPara(String texto) {
        int hash = texto.strip().toLowerCase(Locale.ROOT).hashCode();
        double deslocamentoLatitude = ((hash & 0xFFFF) / 65535.0 - 0.5) * 2 * RAIO_GRAUS;
        double deslocamentoLongitude = (((hash >>> 16) & 0xFFFF) / 65535.0 - 0.5) * 2 * RAIO_GRAUS;
        return new Coordenada(foco.latitude() + deslocamentoLatitude, foco.longitude() + deslocamentoLongitude);
    }
}
