package br.com.rotacerta.veiculo.dominio;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import br.com.rotacerta.compartilhado.dominio.RegraDeNegocioException;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class TabelaDeDesgasteTest {

    private final TabelaDeDesgaste tabela = new TabelaDeDesgaste(new BigDecimal("0.20"), new BigDecimal("0.30"));

    @Test
    void devolveAMediaDoTipoDoVeiculoComQuatroCasas() {
        assertThat(tabela.porKm(TipoVeiculo.MOTO)).isEqualByComparingTo("0.20");
        assertThat(tabela.porKm(TipoVeiculo.CARRO)).isEqualByComparingTo("0.30");
        assertThat(tabela.porKm(TipoVeiculo.MOTO).scale()).isEqualTo(4);
    }

    @Test
    void aceitaZeroParaDesligarODesgaste() {
        assertThat(new TabelaDeDesgaste(BigDecimal.ZERO, BigDecimal.ZERO).porKm(TipoVeiculo.CARRO))
                .isEqualByComparingTo("0");
    }

    @Test
    void rejeitaValoresNegativosOuAusentes() {
        assertThatThrownBy(() -> new TabelaDeDesgaste(new BigDecimal("-0.01"), BigDecimal.ONE))
                .isInstanceOf(RegraDeNegocioException.class)
                .hasMessageContaining("moto");
        assertThatThrownBy(() -> new TabelaDeDesgaste(BigDecimal.ONE, null))
                .isInstanceOf(RegraDeNegocioException.class)
                .hasMessageContaining("carro");
    }
}
