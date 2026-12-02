package br.com.rotacerta.corrida.adaptador.web;

import br.com.rotacerta.corrida.aplicacao.RegistrarCorridaComando;
import br.com.rotacerta.corrida.dominio.Corrida;
import br.com.rotacerta.corrida.dominio.DetalhesCorrida;
import br.com.rotacerta.corrida.dominio.ModoDistancia;
import br.com.rotacerta.corrida.dominio.Ponto;
import br.com.rotacerta.veiculo.dominio.TipoCombustivel;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

final class CorridaDtos {

    private CorridaDtos() {
    }

    @Schema(description = "Informe origem e destino para calcular a distância pela API de mapas, "
            + "ou distanciaKm para informar manualmente.")
    record CorridaRequest(
            @Schema(description = "Nulo = veículo padrão da jornada") UUID veiculoId,
            @Size(max = 300) String origem,
            @Size(max = 300) String destino,
            @Schema(description = "Se informada, a API de mapas não é chamada")
            @DecimalMin(value = "0.0", inclusive = false, message = "A distância deve ser maior que zero.")
            @DecimalMax(value = "2000.0", message = "Distância máxima de 2.000 km.") BigDecimal distanciaKm,
            @Schema(description = "Nulo = combustível da jornada") TipoCombustivel combustivel,
            @Schema(description = "Nulo = preço do litro da jornada")
            @DecimalMin(value = "0.0", inclusive = false) @DecimalMax("50.0") BigDecimal precoLitro,
            @DecimalMin(value = "0.0", message = "O valor recebido não pode ser negativo.")
            @Digits(integer = 8, fraction = 2) BigDecimal valorRecebido,
            @Size(max = 40) String plataforma,
            @Size(max = 500) String observacao) {

        RegistrarCorridaComando paraComando() {
            return new RegistrarCorridaComando(veiculoId, origem, destino, distanciaKm, combustivel, precoLitro,
                    new DetalhesCorrida(valorRecebido, plataforma, observacao));
        }
    }

    record DetalhesRequest(
            @DecimalMin(value = "0.0", message = "O valor recebido não pode ser negativo.")
            @Digits(integer = 8, fraction = 2) BigDecimal valorRecebido,
            @Size(max = 40) String plataforma,
            @Size(max = 500) String observacao) {

        DetalhesCorrida paraDominio() {
            return new DetalhesCorrida(valorRecebido, plataforma, observacao);
        }
    }

    record PontoResponse(String endereco, Double latitude, Double longitude) {

        static PontoResponse de(Ponto ponto) {
            return ponto == null ? null : new PontoResponse(ponto.endereco(), ponto.latitude(), ponto.longitude());
        }
    }

    record CorridaResponse(
            @Schema(description = "Nulo em simulações") UUID id,
            UUID jornadaId,
            UUID veiculoId,
            PontoResponse origem,
            PontoResponse destino,
            BigDecimal distanciaKm,
            Integer duracaoMinutos,
            ModoDistancia modoDistancia,
            TipoCombustivel combustivel,
            BigDecimal precoLitro,
            BigDecimal consumoKmPorLitro,
            BigDecimal litros,
            BigDecimal custoCombustivel,
            @Schema(description = "Custo de desgaste do veículo por km usado no cálculo") BigDecimal custoDesgasteKm,
            @Schema(description = "Desgaste do veículo nesta corrida") BigDecimal custoDesgaste,
            @Schema(description = "Combustível + desgaste") BigDecimal custoTotal,
            BigDecimal valorRecebido,
            @Schema(description = "Valor recebido menos o custo total") BigDecimal saldo,
            String plataforma,
            String observacao,
            Instant registradaEm) {

        static CorridaResponse de(Corrida corrida) {
            return de(corrida, corrida.id());
        }

        static CorridaResponse simulacao(Corrida corrida) {
            return de(corrida, null);
        }

        private static CorridaResponse de(Corrida corrida, UUID id) {
            return new CorridaResponse(
                    id,
                    corrida.jornadaId(),
                    corrida.veiculoId(),
                    PontoResponse.de(corrida.percurso().origem()),
                    PontoResponse.de(corrida.percurso().destino()),
                    corrida.percurso().distanciaKm(),
                    corrida.percurso().duracaoMinutos(),
                    corrida.percurso().modo(),
                    corrida.parametros().combustivel(),
                    corrida.parametros().precoLitro(),
                    corrida.parametros().consumoKmPorLitro(),
                    corrida.custo().litros(),
                    corrida.custo().valor(),
                    corrida.parametros().custoDesgastePorKm(),
                    corrida.custoDesgaste(),
                    corrida.custoTotal(),
                    corrida.detalhes().valorRecebido(),
                    corrida.saldo(),
                    corrida.detalhes().plataforma(),
                    corrida.detalhes().observacao(),
                    corrida.registradaEm());
        }
    }
}
