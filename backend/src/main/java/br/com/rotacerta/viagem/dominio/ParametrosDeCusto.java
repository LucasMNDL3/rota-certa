package br.com.rotacerta.viagem.dominio;

import br.com.rotacerta.compartilhado.dominio.Validar;
import br.com.rotacerta.veiculo.dominio.TipoCombustivel;
import java.math.BigDecimal;

/**
 * Valores usados no cálculo do custo da viagem. São copiados para a viagem quando ela é salva (snapshot):
 * editar o veículo depois não muda o custo de viagens já feitas (RN08, ADR 0005).
 *
 * @param custoDesgastePorKm média de desgaste por km do tipo do veículo (RN25)
 */
public record ParametrosDeCusto(TipoCombustivel combustivel, BigDecimal precoLitro, BigDecimal consumoKmPorLitro,
                                BigDecimal custoDesgastePorKm) {

    static final BigDecimal PRECO_MAXIMO_LITRO = new BigDecimal("50");
    static final BigDecimal CONSUMO_MAXIMO = new BigDecimal("100");
    static final BigDecimal DESGASTE_MAXIMO_POR_KM = new BigDecimal("1000");

    public ParametrosDeCusto {
        Validar.obrigatorio(combustivel, "combustível");
        precoLitro = Validar.positivo(precoLitro, "preço do litro", PRECO_MAXIMO_LITRO, 3);
        consumoKmPorLitro = Validar.positivo(consumoKmPorLitro, "consumo", CONSUMO_MAXIMO, 2);
        custoDesgastePorKm = custoDesgastePorKm == null
                ? BigDecimal.ZERO.setScale(4)
                : Validar.naoNegativoOpcional(custoDesgastePorKm, "desgaste por km", DESGASTE_MAXIMO_POR_KM, 4);
    }

    /** Parâmetros sem custo de desgaste. */
    public ParametrosDeCusto(TipoCombustivel combustivel, BigDecimal precoLitro, BigDecimal consumoKmPorLitro) {
        this(combustivel, precoLitro, consumoKmPorLitro, BigDecimal.ZERO);
    }
}
