package br.com.rotacerta.mapa.adaptador;

import br.com.rotacerta.mapa.adaptador.ors.OpenRouteServiceProvedor;
import br.com.rotacerta.mapa.adaptador.simulado.ProvedorDeMapasSimulado;
import br.com.rotacerta.mapa.aplicacao.porta.ProvedorDeMapas;
import br.com.rotacerta.mapa.dominio.Coordenada;
import java.util.Locale;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

/** Escolhe a implementação da porta {@link ProvedorDeMapas} conforme {@code rotacerta.mapa.provedor}. */
@Configuration
class ConfiguracaoMapa {

    private static final Logger log = LoggerFactory.getLogger(ConfiguracaoMapa.class);

    @Bean
    ProvedorDeMapas provedorDeMapas(PropriedadesMapa propriedades, RestClient.Builder restClientBuilder) {
        Coordenada foco = new Coordenada(propriedades.focoLatitude(), propriedades.focoLongitude());
        String escolha = propriedades.provedor().strip().toLowerCase(Locale.ROOT);

        ProvedorDeMapas provedor = switch (escolha) {
            case "ors" -> openRouteService(propriedades, restClientBuilder, foco);
            case "simulado" -> new ProvedorDeMapasSimulado(foco);
            case "auto" -> propriedades.ors().temChave()
                    ? openRouteService(propriedades, restClientBuilder, foco)
                    : new ProvedorDeMapasSimulado(foco);
            default -> throw new IllegalStateException(
                    "rotacerta.mapa.provedor inválido: '" + propriedades.provedor() + "'. Use auto, ors ou simulado.");
        };

        if (provedor.simulado()) {
            log.warn("Provedor de mapas SIMULADO ativo: as distâncias são fictícias. "
                    + "Defina ORS_API_KEY para usar o OpenRouteService.");
        } else {
            log.info("Provedor de mapas ativo: {}", provedor.nome());
        }
        return provedor;
    }

    private static ProvedorDeMapas openRouteService(PropriedadesMapa propriedades, RestClient.Builder builder,
                                                    Coordenada foco) {
        PropriedadesMapa.Ors ors = propriedades.ors();
        if (!ors.temChave()) {
            throw new IllegalStateException("rotacerta.mapa.provedor=ors exige a variável ORS_API_KEY.");
        }
        SimpleClientHttpRequestFactory fabrica = new SimpleClientHttpRequestFactory();
        fabrica.setConnectTimeout(ors.timeout());
        fabrica.setReadTimeout(ors.timeout());
        return new OpenRouteServiceProvedor(builder.requestFactory(fabrica), ors, foco);
    }
}
