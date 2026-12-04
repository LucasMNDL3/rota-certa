package br.com.rotacerta.veiculo.adaptador;

import br.com.rotacerta.veiculo.dominio.TabelaDeDesgaste;
import br.com.rotacerta.veiculo.dominio.TipoVeiculo;
import java.math.BigDecimal;
import java.util.Map;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Publica a {@link TabelaDeDesgaste} a partir de {@code rotacerta.desgaste.*}.
 * Os padrões e as fontes de cada valor estão em docs/adr/0013.
 */
@Configuration
class ConfiguracaoDesgaste {

    @Bean
    TabelaDeDesgaste tabelaDeDesgaste(PropriedadesDesgaste propriedades) {
        return new TabelaDeDesgaste(Map.of(
                TipoVeiculo.CARRO, propriedades.carroPorKm(),
                TipoVeiculo.CAMINHONETE, propriedades.caminhonetePorKm(),
                TipoVeiculo.VAN, propriedades.vanPorKm(),
                TipoVeiculo.CAMINHAO, propriedades.caminhaoPorKm(),
                TipoVeiculo.GUINCHO, propriedades.guinchoPorKm()));
    }

    /** Variáveis DESGASTE_CARRO_POR_KM, DESGASTE_CAMINHONETE_POR_KM, DESGASTE_VAN_POR_KM etc. */
    @ConfigurationProperties(prefix = "rotacerta.desgaste")
    record PropriedadesDesgaste(
            @DefaultValue("0.30") BigDecimal carroPorKm,
            @DefaultValue("0.55") BigDecimal caminhonetePorKm,
            @DefaultValue("0.65") BigDecimal vanPorKm,
            @DefaultValue("1.00") BigDecimal caminhaoPorKm,
            @DefaultValue("0.90") BigDecimal guinchoPorKm) {
    }
}
