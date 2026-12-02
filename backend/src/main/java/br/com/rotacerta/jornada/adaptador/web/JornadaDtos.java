package br.com.rotacerta.jornada.adaptador.web;

import br.com.rotacerta.jornada.dominio.DadosJornada;
import br.com.rotacerta.jornada.dominio.Jornada;
import br.com.rotacerta.veiculo.dominio.TipoCombustivel;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

final class JornadaDtos {

    private JornadaDtos() {
    }

    record JornadaRequest(
            @NotNull(message = "Informe a data da jornada.") LocalDate data,
            UUID veiculoPadraoId,
            @NotNull(message = "Informe o combustível do dia.") TipoCombustivel combustivel,
            @NotNull(message = "Informe o preço do litro.")
            @DecimalMin(value = "0.0", inclusive = false, message = "O preço do litro deve ser maior que zero.")
            @DecimalMax(value = "50.0", message = "Preço do litro acima do limite.")
            @Digits(integer = 2, fraction = 3) BigDecimal precoLitro,
            @Size(max = 500) String observacao) {

        DadosJornada paraDominio() {
            return new DadosJornada(data, veiculoPadraoId, combustivel, precoLitro, observacao);
        }
    }

    record JornadaResponse(
            UUID id,
            LocalDate data,
            UUID veiculoPadraoId,
            TipoCombustivel combustivel,
            BigDecimal precoLitro,
            String observacao) {

        static JornadaResponse de(Jornada jornada) {
            return new JornadaResponse(jornada.id(), jornada.data(), jornada.veiculoPadraoId(),
                    jornada.combustivel(), jornada.precoLitro(), jornada.observacao());
        }
    }
}
