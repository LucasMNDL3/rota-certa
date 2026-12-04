package br.com.rotacerta.mapa.dominio;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;

import br.com.rotacerta.compartilhado.dominio.RegraDeNegocioException;
import java.util.List;
import org.junit.jupiter.api.Test;

class TrajetoTest {

    private static final Coordenada GOIANIA = new Coordenada(-16.6869, -49.2648);
    private static final Coordenada BRASILIA = new Coordenada(-15.7939, -47.8828);

    @Test
    void converteMetrosParaKmComDuasCasasESegundosParaMinutosArredondandoParaCima() {
        LocalEncontrado origem = new LocalEncontrado("A", GOIANIA);
        LocalEncontrado destino = new LocalEncontrado("B", BRASILIA);

        Trajeto trajeto = Trajeto.de(List.of(origem, destino), new Trecho(7_404.6, 61));

        assertThat(trajeto.distanciaKm()).isEqualByComparingTo("7.40");
        assertThat(trajeto.duracaoMinutos()).isEqualTo(2);
    }

    @Test
    void distanciaEmLinhaRetaEntreGoianiaEBrasilia() {
        double km = GOIANIA.distanciaEmLinhaRetaMetros(BRASILIA) / 1000;

        assertThat(km).isCloseTo(178, within(3.0));
    }

    @Test
    void rejeitaCoordenadaInvalida() {
        assertThatThrownBy(() -> new Coordenada(91, 0)).isInstanceOf(RegraDeNegocioException.class);
    }
}
