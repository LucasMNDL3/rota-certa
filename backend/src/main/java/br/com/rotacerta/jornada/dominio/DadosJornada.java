package br.com.rotacerta.jornada.dominio;

import br.com.rotacerta.veiculo.dominio.TipoCombustivel;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Dados editáveis de uma jornada.
 *
 * @param veiculoPadraoId veículo usado nas corridas que não informarem outro (RN05). Opcional.
 * @param combustivel     combustível usado no dia (RN06)
 * @param precoLitro      preço pago pelo litro no dia (RN06)
 */
public record DadosJornada(
        LocalDate data,
        UUID veiculoPadraoId,
        TipoCombustivel combustivel,
        BigDecimal precoLitro,
        String observacao) {
}
