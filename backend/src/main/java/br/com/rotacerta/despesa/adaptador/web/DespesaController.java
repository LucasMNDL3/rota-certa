package br.com.rotacerta.despesa.adaptador.web;

import br.com.rotacerta.compartilhado.seguranca.IdEntregador;
import br.com.rotacerta.despesa.aplicacao.DespesaServico;
import br.com.rotacerta.despesa.dominio.CategoriaDespesa;
import br.com.rotacerta.despesa.dominio.DadosDespesa;
import br.com.rotacerta.despesa.dominio.Despesa;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.net.URI;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/jornadas/{jornadaId}/despesas")
@Tag(name = "Despesas", description = "Gastos da jornada além do combustível")
class DespesaController {

    private final DespesaServico servico;

    DespesaController(DespesaServico servico) {
        this.servico = servico;
    }

    @GetMapping
    @Operation(summary = "Lista as despesas da jornada")
    List<DespesaResponse> listar(@IdEntregador UUID entregadorId, @PathVariable UUID jornadaId) {
        return servico.listarDaJornada(entregadorId, jornadaId).stream().map(DespesaResponse::de).toList();
    }

    @PostMapping
    @Operation(summary = "Registra uma despesa")
    ResponseEntity<DespesaResponse> registrar(@IdEntregador UUID entregadorId, @PathVariable UUID jornadaId,
                                              @Valid @RequestBody DespesaRequest requisicao) {
        DespesaResponse criada = DespesaResponse.de(servico.registrar(entregadorId, jornadaId, requisicao.paraDominio()));
        return ResponseEntity
                .created(URI.create("/api/jornadas/" + jornadaId + "/despesas/" + criada.id()))
                .body(criada);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Atualiza uma despesa")
    DespesaResponse atualizar(@IdEntregador UUID entregadorId, @PathVariable UUID jornadaId, @PathVariable UUID id,
                              @Valid @RequestBody DespesaRequest requisicao) {
        return DespesaResponse.de(servico.atualizar(entregadorId, jornadaId, id, requisicao.paraDominio()));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Exclui uma despesa")
    void excluir(@IdEntregador UUID entregadorId, @PathVariable UUID jornadaId, @PathVariable UUID id) {
        servico.excluir(entregadorId, jornadaId, id);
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

    record DespesaResponse(UUID id, UUID jornadaId, CategoriaDespesa categoria, String descricao,
                           BigDecimal valor, Instant registradaEm) {

        static DespesaResponse de(Despesa despesa) {
            return new DespesaResponse(despesa.id(), despesa.jornadaId(), despesa.categoria(), despesa.descricao(),
                    despesa.valor(), despesa.registradaEm());
        }
    }
}
