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
 *   <li>Geocodificação: {@code GET /pelias/v1/search}</li>
 *   <li>Autocomplete: {@code GET /pelias/v1/autocomplete}</li>
 *   <li>Rota: {@code POST /openrouteservice/v2/directions/{perfil}}</li>
 * </ul>
 *
 * Os caminhos são os da API unificada da HeiGIT ({@code api.heigit.org}), que substituiu
 * {@code api.openrouteservice.org}, desligada em novembro de 2026.
 * As buscas são restritas ao país configurado e priorizam resultados perto do ponto de foco.
 */
public class OpenRouteServiceProvedor implements ProvedorDeMapas {

    static final String CAMINHO_BUSCA = "/pelias/v1/search";
    static final String CAMINHO_AUTOCOMPLETE = "/pelias/v1/autocomplete";
    static final String CAMINHO_ROTA = "/openrouteservice/v2/directions/{perfil}";

    /** {@code driving-hgv} é o perfil de veículo pesado (heavy goods vehicle) do ORS. */
    private static final Map<PerfilDeRota, String> PERFIS = Map.of(
            PerfilDeRota.CARRO, "driving-car",
            PerfilDeRota.PESADO, "driving-hgv");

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
        return buscarEnderecos(CAMINHO_BUSCA, endereco, 1).stream().findFirst();
    }

    @Override
    public List<LocalEncontrado> sugerir(String texto, int limite) {
        return buscarEnderecos(CAMINHO_AUTOCOMPLETE, texto, limite);
    }

    @Override
    public Trecho rotear(List<Coordenada> pontos, PerfilDeRota perfil) {
        // O ORS usa a ordem [longitude, latitude]
        Map<String, Object> corpo = Map.of("coordinates", pontos.stream()
                .map(ponto -> List.of(ponto.longitude(), ponto.latitude()))
                .toList());

        RespostasOrs.Rotas resposta = executar(() -> http.post()
                .uri(CAMINHO_ROTA, PERFIS.get(perfil))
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
                .header(HttpHeaders.AUTHORIZATION, configuracao.chaveApi())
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
                default -> new ServicoExternoIndisponivelException(
                        "A API de mapas recusou a requisição (HTTP " + erro.getStatusCode().value() + ").", erro);
            };
        } catch (RestClientException erro) {
            throw new ServicoExternoIndisponivelException(
                    "A API de mapas não respondeu. Tente de novo ou informe a distância manualmente.", erro);
        }
    }
}
