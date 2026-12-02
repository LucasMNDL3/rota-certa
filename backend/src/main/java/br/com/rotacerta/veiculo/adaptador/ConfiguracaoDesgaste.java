package br.com.rotacerta.veiculo.adaptador;

import br.com.rotacerta.veiculo.dominio.TabelaDeDesgaste;
import java.math.BigDecimal;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Publica a {@link TabelaDeDesgaste} a partir de {@code rotacerta.desgaste.*}.
 * Os padrões e as fontes de cada valor estão em docs/adr/0009.
 */
@Configuration
class ConfiguracaoDesgaste {

    @Bean
    TabelaDeDesgaste tabelaDeDesgaste(PropriedadesDesgaste propriedades) {
        return new TabelaDeDesgaste(propriedades.motoPorKm(), propriedades.carroPorKm());
    }

    /**
     * @param motoPorKm  variável DESGASTE_MOTO_POR_KM; padrão R$ 0,20
     * @param carroPorKm variável DESGASTE_CARRO_POR_KM; padrão R$ 0,30
     */
    @ConfigurationProperties(prefix = "rotacerta.desgaste")
    record PropriedadesDesgaste(
            @DefaultValue("0.20") BigDecimal motoPorKm,
            @DefaultValue("0.30") BigDecimal carroPorKm) {
    }
}
