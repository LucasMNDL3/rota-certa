package br.com.rotacerta.veiculo.adaptador.web;

import br.com.rotacerta.veiculo.dominio.DadosVeiculo;
import br.com.rotacerta.veiculo.dominio.ItemDeDesgaste;
import br.com.rotacerta.veiculo.dominio.TipoCombustivel;
import br.com.rotacerta.veiculo.dominio.TipoVeiculo;
import br.com.rotacerta.veiculo.dominio.Veiculo;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.List;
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
                    @DecimalMax(value = "100.0", message = "Consumo máximo de 100 km/l.") BigDecimal> consumos,
            @Schema(description = "Itens que se desgastam com o uso; o sistema calcula o custo por km")
            @Size(max = 20, message = "Cadastre no máximo 20 itens de desgaste.")
            List<@Valid @NotNull ItemDesgasteRequest> itensDesgaste) {

        DadosVeiculo paraDominio() {
            List<ItemDeDesgaste> itens = itensDesgaste == null
                    ? List.of()
                    : itensDesgaste.stream().map(ItemDesgasteRequest::paraDominio).toList();
            return new DadosVeiculo(apelido, tipo, marca, modelo, ano, placa, consumos, itens);
        }
    }

    @Schema(description = "Ex.: Pneus, R$ 450 a cada 12.000 km")
    record ItemDesgasteRequest(
            @NotBlank(message = "Dê um nome ao item.") @Size(max = 60) String nome,
            @NotNull(message = "Informe o custo do item.")
            @DecimalMin(value = "0.0", inclusive = false, message = "O custo deve ser maior que zero.")
            @Digits(integer = 10, fraction = 2) BigDecimal custo,
            @NotNull(message = "Informe a durabilidade em km.")
            @Min(value = 1, message = "A durabilidade deve ser de pelo menos 1 km.")
            @Max(value = 1_000_000, message = "Durabilidade máxima de 1.000.000 km.") Integer durabilidadeKm) {

        ItemDeDesgaste paraDominio() {
            return new ItemDeDesgaste(nome, custo, durabilidadeKm);
        }
    }

    record ItemDesgasteResponse(String nome, BigDecimal custo, Integer durabilidadeKm, BigDecimal custoPorKm) {

        static ItemDesgasteResponse de(ItemDeDesgaste item) {
            return new ItemDesgasteResponse(item.nome(), item.custo(), item.durabilidadeKm(), item.custoPorKm());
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
            List<ItemDesgasteResponse> itensDesgaste,
            @Schema(description = "Soma do custo por km dos itens de desgaste") BigDecimal custoDesgastePorKm,
            boolean ativo) {

        static VeiculoResponse de(Veiculo veiculo) {
            return new VeiculoResponse(veiculo.id(), veiculo.apelido(), veiculo.tipo(), veiculo.marca(),
                    veiculo.modelo(), veiculo.ano(), veiculo.placa(), veiculo.consumos(),
                    veiculo.itensDesgaste().stream().map(ItemDesgasteResponse::de).toList(),
                    veiculo.custoDesgastePorKm(), veiculo.ativo());
        }
    }
}
