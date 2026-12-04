package br.com.rotacerta.viagem.adaptador.web;

import br.com.rotacerta.compartilhado.excecao.ConflitoDeAgendaException.Recurso;
import br.com.rotacerta.motorista.dominio.Motorista;
import br.com.rotacerta.passageiro.dominio.Passageiro;
import br.com.rotacerta.veiculo.dominio.CategoriaCnh;
import br.com.rotacerta.veiculo.dominio.TipoCombustivel;
import br.com.rotacerta.veiculo.dominio.TipoVeiculo;
import br.com.rotacerta.veiculo.dominio.Veiculo;
import br.com.rotacerta.viagem.aplicacao.Ocupacao;
import br.com.rotacerta.viagem.aplicacao.ViagemComando;
import br.com.rotacerta.viagem.aplicacao.ViagemDetalhada;
import br.com.rotacerta.viagem.dominio.CategoriaDespesa;
import br.com.rotacerta.viagem.dominio.CustosDaViagem;
import br.com.rotacerta.viagem.dominio.DadosDespesa;
import br.com.rotacerta.viagem.dominio.Despesa;
import br.com.rotacerta.viagem.dominio.Local;
import br.com.rotacerta.viagem.dominio.ModoDistancia;
import br.com.rotacerta.viagem.dominio.SituacaoViagem;
import br.com.rotacerta.viagem.dominio.Viagem;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** DTOs de entrada e saída das viagens. */
final class ViagemDtos {

    private ViagemDtos() {
    }

    record ViagemRequest(
            @NotNull(message = "Escolha o veículo.") UUID veiculoId,
            @NotNull(message = "Escolha o motorista.") UUID motoristaId,
            @Size(max = 60, message = "No máximo 60 passageiros.") List<@NotNull UUID> passageiroIds,
            @Schema(description = "Data e hora de saída (ISO-8601 em UTC)", example = "2026-12-10T11:00:00Z")
            @NotNull(message = "Informe a data e a hora de saída.") Instant saida,
            @Schema(description = "Data e hora previstas de retorno (ISO-8601 em UTC)", example = "2026-12-10T21:00:00Z")
            @NotNull(message = "Informe a data e a hora de retorno.") Instant retorno,
            @Schema(example = "Garagem da prefeitura, Goiânia, GO")
            @NotBlank(message = "Informe o local de saída.") @Size(max = 300) String origem,
            @Schema(example = "[\"Anápolis, GO\", \"Pirenópolis, GO\"]")
            @NotEmpty(message = "Informe pelo menos um destino.")
            @Size(max = 10, message = "No máximo 10 destinos.")
            List<@NotBlank(message = "Preencha todos os destinos.") @Size(max = 300) String> destinos,
            @Schema(description = "Inclui a volta ao local de saída na distância (padrão: sim)")
            Boolean retornaAOrigem,
            @Schema(description = "Preencha só para informar a distância à mão; vazio = calcular pelo mapa")
            @DecimalMin(value = "0.0", inclusive = false, message = "A distância deve ser maior que zero.")
            @DecimalMax(value = "20000", message = "No máximo 20.000 km.") BigDecimal distanciaKm,
            @NotNull(message = "Escolha o combustível.") TipoCombustivel combustivel,
            @NotNull(message = "Informe o preço do litro.")
            @DecimalMin(value = "0.0", inclusive = false, message = "O preço deve ser maior que zero.")
            @DecimalMax(value = "50", message = "No máximo R$ 50 por litro.") BigDecimal precoLitro,
            @Size(max = 500) String observacao,
            @Schema(description = "Número do documento que autoriza a viagem; único quando informado", example = "75")
            @Size(max = 20, message = "A portaria aceita no máximo 20 caracteres.") String portaria) {

        ViagemComando paraComando() {
            return new ViagemComando(veiculoId, motoristaId, passageiroIds == null ? List.of() : passageiroIds,
                    saida, retorno, origem, destinos, retornaAOrigem == null || retornaAOrigem, distanciaKm,
                    combustivel, precoLitro, observacao, portaria);
        }
    }

    /** Troca feita direto na lista de portarias; o que vier nulo continua como está. */
    record EscalaRequest(UUID veiculoId, UUID motoristaId) {
    }

    record ProximaPortariaResponse(@Schema(example = "76") String portaria) {
    }

    record CancelamentoRequest(@Size(max = 300) String motivo) {
    }

    record DespesaRequest(
            @NotNull(message = "Escolha a categoria.") CategoriaDespesa categoria,
            @Size(max = 200) String descricao,
            @NotNull(message = "Informe o valor.")
            @DecimalMin(value = "0.0", inclusive = false, message = "O valor deve ser maior que zero.")
            @Digits(integer = 8, fraction = 2) BigDecimal valor) {

        DadosDespesa paraDominio() {
            return new DadosDespesa(categoria, descricao, valor);
        }
    }

    record VeiculoResumo(UUID id, String prefixo, TipoVeiculo tipo, String modelo, String placa, int lugares,
                         CategoriaCnh categoriaCnh) {

        static VeiculoResumo de(Veiculo veiculo) {
            return new VeiculoResumo(veiculo.id(), veiculo.prefixo(), veiculo.tipo(), veiculo.modelo(),
                    veiculo.placa(), veiculo.lugares(), veiculo.categoriaCnh());
        }
    }

    record MotoristaResumo(UUID id, String nome, String telefone) {

        static MotoristaResumo de(Motorista motorista) {
            return new MotoristaResumo(motorista.id(), motorista.nome(), motorista.telefone());
        }
    }

    record PassageiroResumo(UUID id, String nome, String documento, String telefone) {

        static PassageiroResumo de(Passageiro passageiro) {
            return new PassageiroResumo(passageiro.id(), passageiro.nome(), passageiro.documento(),
                    passageiro.telefone());
        }
    }

    record LocalResponse(String endereco, Double latitude, Double longitude) {

        static LocalResponse de(Local local) {
            return new LocalResponse(local.endereco(), local.latitude(), local.longitude());
        }
    }

    record CustosResponse(BigDecimal combustivel, BigDecimal desgaste, BigDecimal despesas, BigDecimal total,
                          BigDecimal custoPorKm, BigDecimal custoPorPassageiro) {

        static CustosResponse de(CustosDaViagem custos) {
            return new CustosResponse(custos.combustivel(), custos.desgaste(), custos.despesas(), custos.total(),
                    custos.custoPorKm(), custos.custoPorPassageiro());
        }
    }

    record DespesaResponse(UUID id, UUID viagemId, CategoriaDespesa categoria, String descricao, BigDecimal valor,
                           Instant registradaEm) {

        static DespesaResponse de(Despesa despesa) {
            return new DespesaResponse(despesa.id(), despesa.viagemId(), despesa.categoria(), despesa.descricao(),
                    despesa.valor(), despesa.registradaEm());
        }
    }

    record ViagemResponse(
            UUID id,
            @Schema(description = "Número do documento que autoriza a viagem, quando informado") String portaria,
            SituacaoViagem situacao,
            Instant saida,
            Instant retorno,
            VeiculoResumo veiculo,
            MotoristaResumo motorista,
            List<PassageiroResumo> passageiros,
            LocalResponse origem,
            List<LocalResponse> destinos,
            boolean retornaAOrigem,
            BigDecimal distanciaKm,
            Integer duracaoMinutos,
            ModoDistancia modoDistancia,
            TipoCombustivel combustivel,
            BigDecimal precoLitro,
            BigDecimal consumoKmPorLitro,
            BigDecimal litros,
            @Schema(description = "Média de desgaste por km usada no cálculo")
            BigDecimal custoDesgasteKm,
            CustosResponse custos,
            List<DespesaResponse> despesas,
            String observacao,
            String motivoCancelamento,
            Instant canceladaEm,
            Instant criadaEm) {

        static ViagemResponse de(ViagemDetalhada detalhe) {
            Viagem viagem = detalhe.viagem();
            return new ViagemResponse(
                    viagem.id(),
                    viagem.portaria(),
                    detalhe.situacao(),
                    viagem.saida(),
                    viagem.retorno(),
                    VeiculoResumo.de(detalhe.veiculo()),
                    MotoristaResumo.de(detalhe.motorista()),
                    detalhe.passageiros().stream().map(PassageiroResumo::de).toList(),
                    LocalResponse.de(viagem.percurso().origem()),
                    viagem.percurso().destinos().stream().map(LocalResponse::de).toList(),
                    viagem.percurso().retornaAOrigem(),
                    viagem.percurso().distanciaKm(),
                    viagem.percurso().duracaoMinutos(),
                    viagem.percurso().modo(),
                    viagem.parametros().combustivel(),
                    viagem.parametros().precoLitro(),
                    viagem.parametros().consumoKmPorLitro(),
                    viagem.custoCombustivel().litros(),
                    viagem.parametros().custoDesgastePorKm(),
                    CustosResponse.de(detalhe.custos()),
                    detalhe.despesas().stream().map(DespesaResponse::de).toList(),
                    viagem.observacao(),
                    viagem.motivoCancelamento(),
                    viagem.canceladaEm(),
                    viagem.criadaEm());
        }
    }

    record OcupacaoResponse(Recurso recurso, UUID recursoId, UUID viagemId, String motivo) {

        static OcupacaoResponse de(Ocupacao ocupacao) {
            return new OcupacaoResponse(ocupacao.recurso(), ocupacao.recursoId(), ocupacao.viagemId(),
                    ocupacao.motivo());
        }
    }
}
