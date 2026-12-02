package br.com.rotacerta.corrida.dominio;

import br.com.rotacerta.compartilhado.dominio.Validar;
import java.math.BigDecimal;

/**
 * Informações da corrida que o entregador pode editar depois do registro (RF10).
 *
 * @param valorRecebido quanto a corrida pagou; nulo conta como R$ 0,00 nos relatórios (RN11)
 * @param plataforma    ex.: iFood, 99Food, Rappi, particular
 */
public record DetalhesCorrida(BigDecimal valorRecebido, String plataforma, String observacao) {

    static final BigDecimal VALOR_MAXIMO = new BigDecimal("100000");

    public static final DetalhesCorrida VAZIO = new DetalhesCorrida(null, null, null);

    public DetalhesCorrida {
        valorRecebido = Validar.naoNegativoOpcional(valorRecebido, "valor recebido", VALOR_MAXIMO, 2);
        plataforma = Validar.textoOpcional(plataforma, "plataforma", 40);
        observacao = Validar.textoOpcional(observacao, "observação", 500);
    }
}
