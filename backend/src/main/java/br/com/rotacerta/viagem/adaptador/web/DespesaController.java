package br.com.rotacerta.viagem.adaptador.web;

import br.com.rotacerta.viagem.adaptador.web.ViagemDtos.DespesaRequest;
import br.com.rotacerta.viagem.adaptador.web.ViagemDtos.DespesaResponse;
import br.com.rotacerta.viagem.aplicacao.DespesaServico;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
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
@RequestMapping("/api/viagens/{viagemId}/despesas")
@Tag(name = "Despesas", description = "Gastos da viagem além do combustível")
class DespesaController {

    private final DespesaServico servico;

    DespesaController(DespesaServico servico) {
        this.servico = servico;
    }

    @GetMapping
    @Operation(summary = "Lista as despesas da viagem")
    List<DespesaResponse> listar(@PathVariable UUID viagemId) {
        return servico.listarDaViagem(viagemId).stream().map(DespesaResponse::de).toList();
    }

    @PostMapping
    @Operation(summary = "Registra uma despesa")
    ResponseEntity<DespesaResponse> registrar(@PathVariable UUID viagemId,
                                              @Valid @RequestBody DespesaRequest requisicao) {
        DespesaResponse criada = DespesaResponse.de(servico.registrar(viagemId, requisicao.paraDominio()));
        return ResponseEntity.created(URI.create("/api/viagens/" + viagemId + "/despesas/" + criada.id()))
                .body(criada);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Atualiza uma despesa")
    DespesaResponse atualizar(@PathVariable UUID viagemId, @PathVariable UUID id,
                              @Valid @RequestBody DespesaRequest requisicao) {
        return DespesaResponse.de(servico.atualizar(viagemId, id, requisicao.paraDominio()));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Exclui uma despesa")
    void excluir(@PathVariable UUID viagemId, @PathVariable UUID id) {
        servico.excluir(viagemId, id);
    }
}
