package br.com.rotacerta.veiculo.dominio;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

@DisplayName("Categorias de CNH (RN11)")
class CategoriaCnhTest {

    @ParameterizedTest(name = "CNH {0} dirige veículo que exige {1}: {2}")
    @CsvSource({
        "B,  B, true",
        "B,  C, false",
        "C,  B, true",
        "C,  D, false",
        "D,  C, true",
        "D,  E, false",
        "E,  D, true",
        "A,  B, false",
        "AB, B, true",
        "AC, C, true",
        "AD, E, false",
        "AE, E, true",
    })
    void escadaDeCategorias(CategoriaCnh motorista, CategoriaCnh exigida, boolean esperado) {
        assertThat(motorista.cobre(exigida)).isEqualTo(esperado);
    }

    @ParameterizedTest
    @CsvSource({"A, false", "B, true", "C, true", "D, true", "E, true", "AB, false", "AE, false"})
    void soBCDEPodemSerExigidasPorVeiculo(CategoriaCnh categoria, boolean esperado) {
        assertThat(categoria.podeSerExigidaPorVeiculo()).isEqualTo(esperado);
    }
}
