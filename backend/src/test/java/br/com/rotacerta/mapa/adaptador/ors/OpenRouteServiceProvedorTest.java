package br.com.rotacerta.mapa.adaptador.ors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.queryParam;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import br.com.rotacerta.compartilhado.excecao.ServicoExternoIndisponivelException;
import br.com.rotacerta.mapa.adaptador.PropriedadesMapa;
import br.com.rotacerta.mapa.aplicacao.EnderecoNaoEncontradoException;
import br.com.rotacerta.mapa.dominio.Coordenada;
import br.com.rotacerta.mapa.dominio.LocalEncontrado;
import br.com.rotacerta.mapa.dominio.PerfilDeRota;
import br.com.rotacerta.mapa.dominio.Trecho;
import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

/** Testa o adaptador contra respostas reais do ORS, sem chamar a internet. */
class OpenRouteServiceProvedorTest {

    private static final String URL = "https://ors.teste";
    private static final Coordenada GOIANIA = new Coordenada(-16.6869, -49.2648);

    private static final String GEOCODIFICACAO = """
            {
              "type": "FeatureCollection",
              "features": [{
                "type": "Feature",
                "geometry": { "type": "Point", "coordinates": [-49.2539, -16.6799] },
                "properties": { "label": "Praça Cívica, Goiânia, GO, Brasil", "confidence": 0.9 }
              }]
            }
            """;

    private MockRestServiceServer servidor;
    private OpenRouteServiceProvedor provedor;

    @BeforeEach
    void configurar() {
        RestClient.Builder builder = RestClient.builder();
        servidor = MockRestServiceServer.bindTo(builder).build();
        provedor = new OpenRouteServiceProvedor(builder,
                new PropriedadesMapa.Ors(URL, "chave-teste", "BR", Duration.ofSeconds(5)), GOIANIA);
    }

    @Test
    void geocodificaComBuscaRestritaAoPaisEFocoNaCidade() {
        servidor.expect(requestTo(startsWith(URL + "/pelias/v1/search")))
                .andExpect(method(HttpMethod.GET))
                .andExpect(queryParam("api_key", "chave-teste"))
                .andExpect(header("Authorization", "chave-teste"))
                .andExpect(queryParam("boundary.country", "BR"))
                .andExpect(queryParam("size", "1"))
                .andExpect(queryParam("focus.point.lat", "-16.6869"))
                .andRespond(withSuccess(GEOCODIFICACAO, MediaType.APPLICATION_JSON));

        LocalEncontrado local = provedor.geocodificar("Praca Civica").orElseThrow();

        assertThat(local.endereco()).isEqualTo("Praça Cívica, Goiânia, GO, Brasil");
        // GeoJSON vem como [longitude, latitude]
        assertThat(local.coordenada()).isEqualTo(new Coordenada(-16.6799, -49.2539));
        servidor.verify();
    }

    @Test
    void geocodificacaoSemResultadosRetornaVazio() {
        servidor.expect(requestTo(startsWith(URL + "/pelias/v1/search")))
                .andRespond(withSuccess("{\"features\": []}", MediaType.APPLICATION_JSON));

        assertThat(provedor.geocodificar("xyzxyz")).isEmpty();
    }

    @Test
    void autocompleteUsaOEndpointProprioEOLimite() {
        servidor.expect(requestTo(startsWith(URL + "/pelias/v1/autocomplete")))
                .andExpect(queryParam("size", "5"))
                .andRespond(withSuccess(GEOCODIFICACAO, MediaType.APPLICATION_JSON));

        List<LocalEncontrado> sugestoes = provedor.sugerir("Praca", 5);

        assertThat(sugestoes).hasSize(1);
    }

    @Test
    void roteiaPorTodasAsParadasEmLonLatComChaveNoCabecalho() {
        servidor.expect(requestTo(URL + "/openrouteservice/v2/directions/driving-car"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("Authorization", "chave-teste"))
                .andExpect(jsonPath("$.coordinates.length()").value(3))
                .andExpect(jsonPath("$.coordinates[0][0]").value(-49.2539))
                .andExpect(jsonPath("$.coordinates[0][1]").value(-16.6799))
                .andExpect(jsonPath("$.coordinates[2][1]").value(-16.6799))
                .andRespond(withSuccess("""
                        {"routes": [{"summary": {"distance": 7404.6, "duration": 812.3}}]}
                        """, MediaType.APPLICATION_JSON));

        Coordenada saida = new Coordenada(-16.6799, -49.2539);
        Trecho trecho = provedor.rotear(List.of(saida, new Coordenada(-16.71, -49.27), saida), PerfilDeRota.CARRO);

        assertThat(trecho.distanciaMetros()).isEqualTo(7404.6);
        assertThat(trecho.duracaoSegundos()).isEqualTo(812.3);
        servidor.verify();
    }

    @Test
    void caminhaoEGuinchoUsamOPerfilDeVeiculoPesado() {
        servidor.expect(requestTo(URL + "/openrouteservice/v2/directions/driving-hgv"))
                .andRespond(withSuccess("""
                        {"routes": [{"summary": {"distance": 55000, "duration": 3600}}]}
                        """, MediaType.APPLICATION_JSON));

        Trecho trecho = provedor.rotear(List.of(GOIANIA, new Coordenada(-16.33, -48.95)), PerfilDeRota.PESADO);

        assertThat(trecho.distanciaMetros()).isEqualTo(55000);
        servidor.verify();
    }

    @Test
    void cotaEsgotadaViraServicoIndisponivel() {
        servidor.expect(requestTo(startsWith(URL + "/pelias/v1/search")))
                .andRespond(withStatus(HttpStatus.TOO_MANY_REQUESTS));

        assertThatThrownBy(() -> provedor.geocodificar("Rua 1"))
                .isInstanceOf(ServicoExternoIndisponivelException.class)
                .hasMessageContaining("cota");
    }

    @Test
    void chaveInvalidaViraServicoIndisponivel() {
        servidor.expect(requestTo(startsWith(URL + "/pelias/v1/search")))
                .andRespond(withStatus(HttpStatus.FORBIDDEN));

        assertThatThrownBy(() -> provedor.geocodificar("Rua 1"))
                .isInstanceOf(ServicoExternoIndisponivelException.class)
                .hasMessageContaining("chave");
    }

    @Test
    void rotaImpossivelViraEnderecoNaoEncontrado() {
        servidor.expect(requestTo(URL + "/openrouteservice/v2/directions/driving-car"))
                .andRespond(withStatus(HttpStatus.NOT_FOUND));

        assertThatThrownBy(() -> provedor.rotear(List.of(GOIANIA, new Coordenada(-16.70, -49.27)), PerfilDeRota.CARRO))
                .isInstanceOf(EnderecoNaoEncontradoException.class);
    }

    @Test
    void outroErroDoClienteInformaOStatusHttp() {
        servidor.expect(requestTo(startsWith(URL + "/pelias/v1/search")))
                .andRespond(withStatus(HttpStatus.GONE));

        assertThatThrownBy(() -> provedor.geocodificar("Rua 1"))
                .isInstanceOf(ServicoExternoIndisponivelException.class)
                .hasMessageContaining("HTTP 410");
    }

    @Test
    void erroNoServidorViraServicoIndisponivel() {
        servidor.expect(requestTo(URL + "/openrouteservice/v2/directions/driving-car"))
                .andRespond(withServerError());

        assertThatThrownBy(() -> provedor.rotear(List.of(GOIANIA, new Coordenada(-16.70, -49.27)), PerfilDeRota.CARRO))
                .isInstanceOf(ServicoExternoIndisponivelException.class);
    }
}
