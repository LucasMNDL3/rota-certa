package br.com.rotacerta.veiculo.dominio;

import br.com.rotacerta.compartilhado.dominio.RegraDeNegocioException;
import br.com.rotacerta.compartilhado.dominio.Validar;
import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Algo que o veículo gasta com o uso e precisa repor de tempos em tempos (RF16).
 * Exemplos: "Pneus: R$ 450 a cada 12.000 km", "Desvalorização: R$ 3.000 a cada 30.000 km".
 *
 * @param custo          quanto custa repor o item, em reais
 * @param durabilidadeKm a cada quantos km o item é reposto
 */
public record ItemDeDesgaste(String nome, BigDecimal custo, Integer durabilidadeKm) {

    static final BigDecimal CUSTO_MAXIMO = new BigDecimal("1000000");
    static final int DURABILIDADE_MAXIMA_KM = 1_000_000;
    /** Escala intermediária: a soma dos itens só é arredondada no fim, em {@link Veiculo#custoDesgastePorKm()}. */
    static final int ESCALA_INTERMEDIARIA = 6;

    public ItemDeDesgaste {
        nome = Validar.textoObrigatorio(nome, "nome do item de desgaste", 60);
        custo = Validar.positivo(custo, "custo do item \"" + nome + "\"", CUSTO_MAXIMO, 2);
        if (durabilidadeKm == null || durabilidadeKm < 1 || durabilidadeKm > DURABILIDADE_MAXIMA_KM) {
            throw new RegraDeNegocioException(
                    "A durabilidade do item \"%s\" deve estar entre 1 e 1.000.000 km.".formatted(nome));
        }
    }

    /** Custo deste item para cada km rodado (RN16). */
    public BigDecimal custoPorKm() {
        return custo.divide(BigDecimal.valueOf(durabilidadeKm), ESCALA_INTERMEDIARIA, RoundingMode.HALF_UP);
    }
}
