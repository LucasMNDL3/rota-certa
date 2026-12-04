package br.com.rotacerta.veiculo.adaptador.web;

import br.com.rotacerta.veiculo.dominio.CategoriaCnh;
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
            @Schema(description = "Identificação do veículo na frota, única", example = "V-01")
            @NotBlank(message = "Informe o prefixo do veículo.") @Size(max = 20) String prefixo,
            @NotNull(message = "Informe o tipo do veículo.") TipoVeiculo tipo,
            @Size(max = 60) String marca,
            @Size(max = 60) String modelo,
            @Min(1950) @Max(2100) Integer ano,
            @Size(max = 10) String placa,
            @Schema(description = "Lugares para passageiros, sem contar o motorista", example = "4")
            @NotNull(message = "Informe quantos passageiros o veículo leva.")
            @Min(value = 0, message = "Os lugares não podem ser negativos.")
            @Max(value = 60, message = "No máximo 60 lugares.") Integer lugares,
            @Schema(description = "Categoria mínima de CNH para dirigir o veículo: B, C, D ou E", example = "B")
            @NotNull(message = "Informe a CNH exigida pelo veículo.") CategoriaCnh categoriaCnh,
            @Schema(description = "Consumo médio em km/l por combustível", example = "{\"GASOLINA\": 38.5}")
            @NotEmpty(message = "Informe o consumo para pelo menos um combustível.")
            Map<@NotNull TipoCombustivel,
                    @NotNull @DecimalMin(value = "1.0", message = "Consumo mínimo de 1 km/l.")
                    @DecimalMax(value = "100.0", message = "Consumo máximo de 100 km/l.") BigDecimal> consumos) {

        DadosVeiculo paraDominio() {
            return new DadosVeiculo(prefixo, tipo, marca, modelo, ano, placa, lugares, categoriaCnh, consumos);
        }
    }

    record VeiculoResponse(
            UUID id,
            String prefixo,
            TipoVeiculo tipo,
            String marca,
            String modelo,
            Integer ano,
            String placa,
            int lugares,
            CategoriaCnh categoriaCnh,
            Map<TipoCombustivel, BigDecimal> consumos,
            @Schema(description = "Média de desgaste por km do tipo do veículo")
            BigDecimal custoDesgastePorKm,
            boolean ativo) {

        static VeiculoResponse de(Veiculo veiculo, TabelaDeDesgaste tabela) {
            return new VeiculoResponse(veiculo.id(), veiculo.prefixo(), veiculo.tipo(), veiculo.marca(),
                    veiculo.modelo(), veiculo.ano(), veiculo.placa(), veiculo.lugares(), veiculo.categoriaCnh(),
                    veiculo.consumos(),
                    tabela.porKm(veiculo.tipo()), veiculo.ativo());
        }
    }
}
