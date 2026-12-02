package br.com.rotacerta.mapa.adaptador;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Configuração da integração com mapas ({@code rotacerta.mapa.*}).
 *
 * @param provedor      {@code auto} (ORS se houver chave, senão simulado), {@code ors} ou {@code simulado}
 * @param focoLatitude  centro usado para priorizar resultados de busca. Padrão: Goiânia.
 * @param focoLongitude centro usado para priorizar resultados de busca. Padrão: Goiânia.
 */
@ConfigurationProperties(prefix = "rotacerta.mapa")
public record PropriedadesMapa(
        @DefaultValue("auto") String provedor,
        @DefaultValue("-16.6869") double focoLatitude,
        @DefaultValue("-49.2648") double focoLongitude,
        @DefaultValue Ors ors) {

    /**
     * @param urlBase  endereço da API unificada da HeiGIT, que hospeda o OpenRouteService
     * @param chaveApi chave gratuita obtida em account.heigit.org (variável ORS_API_KEY)
     * @param pais     código ISO do país para restringir a geocodificação
     * @param timeout  tempo máximo de conexão e de leitura de cada chamada
     */
    public record Ors(
            @DefaultValue("https://api.heigit.org") String urlBase,
            String chaveApi,
            @DefaultValue("BR") String pais,
            @DefaultValue("5s") Duration timeout) {

        public boolean temChave() {
            return chaveApi != null && !chaveApi.isBlank();
        }
    }
}
