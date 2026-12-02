package br.com.rotacerta.mapa.adaptador.ors;

import br.com.rotacerta.compartilhado.excecao.ServicoExternoIndisponivelException;
import br.com.rotacerta.mapa.adaptador.PropriedadesMapa;
import br.com.rotacerta.mapa.aplicacao.EnderecoNaoEncontradoException;
import br.com.rotacerta.mapa.aplicacao.porta.ProvedorDeMapas;
import br.com.rotacerta.mapa.dominio.Coordenada;
import br.com.rotacerta.mapa.dominio.LocalEncontrado;
import br.com.rotacerta.mapa.dominio.PerfilDeRota;
import br.com.rotacerta.mapa.dominio.Trecho;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * Adaptador da porta {@link ProvedorDeMapas} para o OpenRouteService.
 *
 * <ul>
 *   <li>Geocodificação: {@code GET /geocode/search}</li>
 *   <li>Autocomplete: {@code GET /geocode/autocomplete}</li>
 *   <li>Rota: {@code POST /v2/directions/{perfil}}</li>
 * </ul>
 *
 * As buscas são restritas ao país configurado e priorizam resultados perto do ponto de foco.
 */
public class OpenRouteServiceProvedor implements ProvedorDeMapas {

    /** O ORS não tem perfil de moto; para entregas urbanas o perfil de carro é uma boa aproximação. */
    private static final Map<PerfilDeRota, String> PERFIS = Map.of(
            PerfilDeRota.CARRO, "driving-car",
            PerfilDeRota.MOTO, "driving-car");

    private final RestClient http;
    private final PropriedadesMapa.Ors configuracao;
    private final Coordenada foco;

    public OpenRouteServiceProvedor(RestClient.Builder builder, PropriedadesMapa.Ors configuracao, Coordenada foco) {
        this.http = builder.baseUrl(configuracao.urlBase()).build();
        this.configuracao = configuracao;
        this.foco = foco;
    }

    @Override
    public String nome() {
        return "OpenRouteService";
    }

    @Override
    public boolean simulado() {
        return false;
    }

    @Override
    public Optional<LocalEncontrado> geocodificar(String endereco) {
        return buscarEnderecos("/geocode/search", endereco, 1).stream().findFirst();
    }

    @Override
    public List<LocalEncontrado> sugerir(String texto, int limite) {
        return buscarEnderecos("/geocode/autocomplete", texto, limite);
    }

    @Override
    public Trecho rotear(Coordenada origem, Coordenada destino, PerfilDeRota perfil) {
        Map<String, Object> corpo = Map.of("coordinates", List.of(
                List.of(origem.longitude(), origem.latitude()),
                List.of(destino.longitude(), destino.latitude())));

        RespostasOrs.Rotas resposta = executar(() -> http.post()
                .uri("/v2/directions/{perfil}", PERFIS.get(perfil))
                .header(HttpHeaders.AUTHORIZATION, configuracao.chaveApi())
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON)
                .body(corpo)
                .retrieve()
                .body(RespostasOrs.Rotas.class));

        return Optional.ofNullable(resposta)
                .flatMap(RespostasOrs.Rotas::primeiroTrecho)
                .orElseThrow(() -> new EnderecoNaoEncontradoException(
                        "Não foi possível traçar uma rota entre os endereços informados."));
    }

    private List<LocalEncontrado> buscarEnderecos(String caminho, String texto, int quantidade) {
        Map<String, Object> variaveis = Map.of(
                "chave", configuracao.chaveApi(),
                "texto", texto,
                "quantidade", quantidade,
                "pais", configuracao.pais(),
                "latitude", foco.latitude(),
                "longitude", foco.longitude());

        // Valores passados como variáveis de URI são codificados por completo (acentos, vírgulas, "&").
        RespostasOrs.Geocodificacao resposta = executar(() -> http.get()
                .uri(uri -> uri.path(caminho)
                        .queryParam("api_key", "{chave}")
                        .queryParam("text", "{texto}")
                        .queryParam("size", "{quantidade}")
                        .queryParam("boundary.country", "{pais}")
                        .queryParam("focus.point.lat", "{latitude}")
                        .queryParam("focus.point.lon", "{longitude}")
                        .build(variaveis))
                .accept(MediaType.APPLICATION_JSON)
                .retrieve()
                .body(RespostasOrs.Geocodificacao.class));

        return resposta == null ? List.of() : resposta.locais();
    }

    /** Traduz falhas HTTP do ORS em exceções da aplicação. */
    private static <T> T executar(Supplier<T> chamada) {
        try {
            return chamada.get();
        } catch (HttpClientErrorException erro) {
            throw switch (erro.getStatusCode().value()) {
                case 401, 403 -> new ServicoExternoIndisponivelException(
                        "A chave da API de mapas é inválida ou não tem permissão.", erro);
                case 429 -> new ServicoExternoIndisponivelException(
                        "A cota diária da API de mapas acabou. Informe a distância manualmente.", erro);
                case 400, 404 -> new EnderecoNaoEncontradoException(
                        "Não foi possível traçar uma rota entre os endereços informados.");
                default -> new ServicoExternoIndisponivelException("A API de mapas recusou a requisição.", erro);
            };
        } catch (RestClientException erro) {
            throw new ServicoExternoIndisponivelException(
                    "A API de mapas não respondeu. Tente de novo ou informe a distância manualmente.", erro);
        }
    }
}
