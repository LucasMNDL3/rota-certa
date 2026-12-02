package br.com.rotacerta.corrida.dominio;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import br.com.rotacerta.compartilhado.dominio.RegraDeNegocioException;
import java.math.BigDecimal;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

@DisplayName("Calculadora de combustível (RN07)")
class CalculadoraDeCombustivelTest {

    @Test
    @DisplayName("reproduz o exemplo da documentação: moto a 38 km/l, gasolina a R$ 6,29, 7,4 km")
    void exemploDaDocumentacao() {
        CustoCombustivel custo = CalculadoraDeCombustivel.calcular(
                new BigDecimal("7.4"), new BigDecimal("38"), new BigDecimal("6.29"));

        assertThat(custo.litros()).isEqualByComparingTo("0.195");
        assertThat(custo.valor()).isEqualByComparingTo("1.22");
    }

    @Test
    @DisplayName("calcula o custo a partir do valor exato, não dos litros arredondados")
    void custoNaoUsaLitrosArredondados() {
        // 10 km ÷ 3 km/l = 3,3333 L. Com litros arredondados (3,333 × 6) daria R$ 20,00;
        // o valor exato (10 × 6 ÷ 3) também dá R$ 20,00, mas com preço quebrado a diferença aparece:
        // 10 × 6,299 ÷ 3 = 20,9966... → R$ 21,00   |   3,333 × 6,299 = 20,9946 → R$ 20,99
        CustoCombustivel custo = CalculadoraDeCombustivel.calcular(
                new BigDecimal("10"), new BigDecimal("3"), new BigDecimal("6.299"));

        assertThat(custo.litros()).isEqualByComparingTo("3.333");
        assertThat(custo.valor()).isEqualByComparingTo("21.00");
    }

    @ParameterizedTest(name = "{0} km a {1} km/l e R$ {2}/l = {3} L e R$ {4}")
    @CsvSource({
        "1,     40,  6.00,  0.025,  0.15",
        "12.5,  12,  5.89,  1.042,  6.14",
        "100,   10,  6.29,  10.000, 62.90",
        "0.01,  50,  6.29,  0.000,  0.00",
    })
    void calculaComArredondamentoHalfUp(String km, String consumo, String preco, String litros, String valor) {
        CustoCombustivel custo = CalculadoraDeCombustivel.calcular(
                new BigDecimal(km), new BigDecimal(consumo), new BigDecimal(preco));

        assertThat(custo.litros()).isEqualByComparingTo(litros);
        assertThat(custo.valor()).isEqualByComparingTo(valor);
    }

    @Test
    void usaAsEscalasDefinidasNoAdr() {
        CustoCombustivel custo = CalculadoraDeCombustivel.calcular(
                new BigDecimal("7.4"), new BigDecimal("38"), new BigDecimal("6.29"));

        assertThat(custo.litros().scale()).isEqualTo(3);
        assertThat(custo.valor().scale()).isEqualTo(2);
    }

    @ParameterizedTest
    @CsvSource({"0, 38, 6.29", "-1, 38, 6.29", "7.4, 0, 6.29", "7.4, 38, 0"})
    void rejeitaValoresNaoPositivos(String km, String consumo, String preco) {
        assertThatThrownBy(() -> CalculadoraDeCombustivel.calcular(
                new BigDecimal(km), new BigDecimal(consumo), new BigDecimal(preco)))
                .isInstanceOf(RegraDeNegocioException.class)
                .hasMessageContaining("maior que zero");
    }
}
