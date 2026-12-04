package br.com.rotacerta.veiculo.dominio;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import br.com.rotacerta.compartilhado.dominio.RegraDeNegocioException;
import java.math.BigDecimal;
import java.util.EnumMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

class TabelaDeDesgasteTest {

    private static Map<TipoVeiculo, BigDecimal> padrao() {
        Map<TipoVeiculo, BigDecimal> medias = new EnumMap<>(TipoVeiculo.class);
        medias.put(TipoVeiculo.CARRO, new BigDecimal("0.30"));
        medias.put(TipoVeiculo.CAMINHONETE, new BigDecimal("0.55"));
        medias.put(TipoVeiculo.VAN, new BigDecimal("0.65"));
        medias.put(TipoVeiculo.CAMINHAO, new BigDecimal("1.00"));
        medias.put(TipoVeiculo.GUINCHO, new BigDecimal("0.90"));
        return medias;
    }

    @Test
    void devolveAMediaDeCadaTipoComQuatroCasas() {
        TabelaDeDesgaste tabela = new TabelaDeDesgaste(padrao());

        assertThat(tabela.porKm(TipoVeiculo.CAMINHAO)).isEqualByComparingTo("1.00");
        assertThat(tabela.porKm(TipoVeiculo.VAN)).isEqualByComparingTo("0.65");
        assertThat(tabela.porKm(TipoVeiculo.CARRO).scale()).isEqualTo(4);
    }

    @Test
    void todoTipoPrecisaDeMedia() {
        Map<TipoVeiculo, BigDecimal> medias = padrao();
        medias.remove(TipoVeiculo.GUINCHO);

        assertThatThrownBy(() -> new TabelaDeDesgaste(medias))
                .isInstanceOf(RegraDeNegocioException.class)
                .hasMessageContaining("guincho");
    }

    @Test
    void recusaMediaNegativa() {
        Map<TipoVeiculo, BigDecimal> medias = padrao();
        medias.put(TipoVeiculo.CARRO, new BigDecimal("-0.01"));

        assertThatThrownBy(() -> new TabelaDeDesgaste(medias)).isInstanceOf(RegraDeNegocioException.class);
    }
}
