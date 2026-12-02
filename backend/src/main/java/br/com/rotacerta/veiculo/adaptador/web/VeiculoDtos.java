package br.com.rotacerta.veiculo.adaptador.web;

import br.com.rotacerta.veiculo.dominio.DadosVeiculo;
import br.com.rotacerta.veiculo.dominio.TabelaDeDesgaste;
import br.com.rotacerta.veiculo.dominio.TipoCombustivel;
import br.com.rotacerta.veiculo.dominio.TipoVeiculo;
import br.com.rotacerta.veiculo.dominio.Veiculo;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;

final class VeiculoDtos {

    private VeiculoDtos() {
    }

    record VeiculoRequest(
            @NotBlank(message = "Dê um apelido ao veículo.") @Size(max = 60) String apelido,
            @NotNull(message = "Informe o tipo do veículo.") TipoVeiculo tipo,
            @Size(max = 60) String marca,
            @Size(max = 60) String modelo,
            @Min(1950) @Max(2100) Integer ano,
            @Size(max = 10) String placa,
            @Schema(description = "Consumo médio em km/l por combustível", example = "{\"GASOLINA\": 38.5}")
            @NotEmpty(message = "Informe o consumo para pelo menos um combustível.")
            Map<@NotNull TipoCombustivel,
                    @NotNull @DecimalMin(value = "1.0", message = "Consumo mínimo de 1 km/l.")
                    @DecimalMax(value = "100.0", message = "Consumo máximo de 100 km/l.") BigDecimal> consumos) {

        DadosVeiculo paraDominio() {
            return new DadosVeiculo(apelido, tipo, marca, modelo, ano, placa, consumos);
        }
    }

    record VeiculoResponse(
            UUID id,
            String apelido,
            TipoVeiculo tipo,
            String marca,
            String modelo,
            Integer ano,
            String placa,
            Map<TipoCombustivel, BigDecimal> consumos,
            @Schema(description = "Média de desgaste por km do tipo do veículo (moto ou carro)")
            BigDecimal custoDesgastePorKm,
            boolean ativo) {

        static VeiculoResponse de(Veiculo veiculo, TabelaDeDesgaste tabela) {
            return new VeiculoResponse(veiculo.id(), veiculo.apelido(), veiculo.tipo(), veiculo.marca(),
                    veiculo.modelo(), veiculo.ano(), veiculo.placa(), veiculo.consumos(),
                    tabela.porKm(veiculo.tipo()), veiculo.ativo());
        }
    }
}
