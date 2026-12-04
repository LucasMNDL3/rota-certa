package br.com.rotacerta.viagem.dominio;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import br.com.rotacerta.compartilhado.dominio.RegraDeNegocioException;
import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.Test;

class PercursoTest {

    @Test
    void manualIgnoraDestinosVaziosEDescreveOsNomesCurtos() {
        Percurso percurso = Percurso.manual("Garagem", List.of("Anápolis, GO, Brasil", " ", "Pirenópolis, GO"),
                true, new BigDecimal("280"));

        assertThat(percurso.destinos()).hasSize(2);
        assertThat(percurso.descreverDestinos()).isEqualTo("Anápolis, Pirenópolis");
        assertThat(percurso.enderecos()).containsExactly("Garagem", "Anápolis, GO, Brasil", "Pirenópolis, GO");
        assertThat(percurso.modo()).isEqualTo(ModoDistancia.MANUAL);
    }

    @Test
    void exigeAoMenosUmDestino() {
        assertThatThrownBy(() -> Percurso.manual("Garagem", List.of(), true, BigDecimal.TEN))
                .isInstanceOf(RegraDeNegocioException.class)
                .hasMessage("Informe pelo menos um destino.");
    }

    @Test
    void temNoMaximoDezDestinos() {
        List<String> onze = Collections.nCopies(11, "Anápolis");

        assertThatThrownBy(() -> Percurso.manual("Garagem", onze, true, BigDecimal.TEN))
                .isInstanceOf(RegraDeNegocioException.class)
                .hasMessageContaining("10 destinos");
    }

    @Test
    void rotaCalculadaPrecisaDeCoordenadas() {
        assertThatThrownBy(() -> new Percurso(Local.somenteNome("Garagem"), List.of(Local.somenteNome("Anápolis")),
                true, BigDecimal.TEN, 30, ModoDistancia.ROTA_CALCULADA))
                .isInstanceOf(RegraDeNegocioException.class);
    }

    @Test
    void distanciaMaximaDeVinteMilKm() {
        assertThatThrownBy(() -> Percurso.manual("Garagem", List.of("Manaus"), true, new BigDecimal("20000.01")))
                .isInstanceOf(RegraDeNegocioException.class);
    }
}
