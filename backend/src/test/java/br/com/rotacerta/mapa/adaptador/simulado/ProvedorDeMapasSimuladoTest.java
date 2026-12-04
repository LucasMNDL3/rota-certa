package br.com.rotacerta.mapa.adaptador.simulado;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.rotacerta.mapa.dominio.Coordenada;
import br.com.rotacerta.mapa.dominio.LocalEncontrado;
import br.com.rotacerta.mapa.dominio.PerfilDeRota;
import br.com.rotacerta.mapa.dominio.Trecho;
import java.util.List;
import org.junit.jupiter.api.Test;

class ProvedorDeMapasSimuladoTest {

    private static final Coordenada FOCO = new Coordenada(-16.6869, -49.2648);
    private final ProvedorDeMapasSimulado provedor = new ProvedorDeMapasSimulado(FOCO);

    @Test
    void mesmoTextoGeraSempreAMesmaCoordenada() {
        LocalEncontrado primeira = provedor.geocodificar("Praça Cívica, Goiânia").orElseThrow();
        LocalEncontrado segunda = provedor.geocodificar("  praça cívica, goiânia ").orElseThrow();

        assertThat(primeira.coordenada()).isEqualTo(segunda.coordenada());
        assertThat(primeira.endereco()).endsWith("(simulado)");
    }

    @Test
    void coordenadasFicamPertoDoFoco() {
        Coordenada coordenada = provedor.geocodificar("Qualquer endereço").orElseThrow().coordenada();

        assertThat(FOCO.distanciaEmLinhaRetaMetros(coordenada)).isLessThan(15_000);
    }

    @Test
    void distanciaDaRotaSomaOsTrechosComFatorDeTortuosidade() {
        Coordenada a = provedor.geocodificar("Origem").orElseThrow().coordenada();
        Coordenada b = provedor.geocodificar("Destino").orElseThrow().coordenada();

        Trecho trecho = provedor.rotear(List.of(a, b, a), PerfilDeRota.CARRO);

        assertThat(trecho.distanciaMetros())
                .isEqualTo(2 * a.distanciaEmLinhaRetaMetros(b) * ProvedorDeMapasSimulado.FATOR_TORTUOSIDADE);
        assertThat(trecho.duracaoSegundos()).isPositive();
    }

    @Test
    void sugereNoMaximoOLimitePedido() {
        assertThat(provedor.sugerir("Rua 10", 3)).hasSize(3);
    }
}
