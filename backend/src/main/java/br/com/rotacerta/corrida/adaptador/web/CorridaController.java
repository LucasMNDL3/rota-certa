package br.com.rotacerta.corrida.adaptador.web;

import br.com.rotacerta.compartilhado.seguranca.IdEntregador;
import br.com.rotacerta.corrida.adaptador.web.CorridaDtos.CorridaRequest;
import br.com.rotacerta.corrida.adaptador.web.CorridaDtos.CorridaResponse;
import br.com.rotacerta.corrida.adaptador.web.CorridaDtos.DetalhesRequest;
import br.com.rotacerta.corrida.aplicacao.CorridaServico;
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
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/jornadas/{jornadaId}/corridas")
@Tag(name = "Corridas", description = "Corridas da jornada com cálculo automático de combustível")
class CorridaController {

    private final CorridaServico servico;

    CorridaController(CorridaServico servico) {
        this.servico = servico;
    }

    @GetMapping
    @Operation(summary = "Lista as corridas da jornada")
    List<CorridaResponse> listar(@IdEntregador UUID entregadorId, @PathVariable UUID jornadaId) {
        return servico.listarDaJornada(entregadorId, jornadaId).stream().map(CorridaResponse::de).toList();
    }

    @PostMapping
    @Operation(summary = "Registra uma corrida",
            description = "Com origem e destino, a distância é calculada pela API de mapas. Com distanciaKm, é usada a distância informada.")
    ResponseEntity<CorridaResponse> registrar(@IdEntregador UUID entregadorId, @PathVariable UUID jornadaId,
                                              @Valid @RequestBody CorridaRequest requisicao) {
        CorridaResponse criada = CorridaResponse.de(servico.registrar(entregadorId, jornadaId, requisicao.paraComando()));
        return ResponseEntity
                .created(URI.create("/api/jornadas/" + jornadaId + "/corridas/" + criada.id()))
                .body(criada);
    }

    @PostMapping("/simulacao")
    @Operation(summary = "Calcula km, litros e custo sem salvar a corrida")
    CorridaResponse simular(@IdEntregador UUID entregadorId, @PathVariable UUID jornadaId,
                            @Valid @RequestBody CorridaRequest requisicao) {
        return CorridaResponse.simulacao(servico.simular(entregadorId, jornadaId, requisicao.paraComando()));
    }

    @PatchMapping("/{id}")
    @Operation(summary = "Atualiza valor recebido, plataforma e observação",
            description = "Distância e custo não mudam depois do registro (RN08).")
    CorridaResponse atualizarDetalhes(@IdEntregador UUID entregadorId, @PathVariable UUID jornadaId,
                                      @PathVariable UUID id, @Valid @RequestBody DetalhesRequest requisicao) {
        return CorridaResponse.de(servico.atualizarDetalhes(entregadorId, jornadaId, id, requisicao.paraDominio()));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Exclui uma corrida")
    void excluir(@IdEntregador UUID entregadorId, @PathVariable UUID jornadaId, @PathVariable UUID id) {
        servico.excluir(entregadorId, jornadaId, id);
    }
}
