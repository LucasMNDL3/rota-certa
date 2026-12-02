package br.com.rotacerta.jornada.adaptador.web;

import br.com.rotacerta.compartilhado.seguranca.IdEntregador;
import br.com.rotacerta.jornada.adaptador.web.JornadaDtos.JornadaRequest;
import br.com.rotacerta.jornada.adaptador.web.JornadaDtos.JornadaResponse;
import br.com.rotacerta.jornada.aplicacao.JornadaServico;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/jornadas")
@Tag(name = "Jornadas", description = "Dias trabalhados")
class JornadaController {

    private static final ZoneId FUSO_BRASIL = ZoneId.of("America/Sao_Paulo");
    private static final int DIAS_PADRAO = 30;

    private final JornadaServico servico;
    private final Clock relogio;

    JornadaController(JornadaServico servico, Clock relogio) {
        this.servico = servico;
        this.relogio = relogio;
    }

    @GetMapping
    @Operation(summary = "Lista as jornadas do período", description = "Sem parâmetros, retorna os últimos 30 dias.")
    List<JornadaResponse> listar(
            @IdEntregador UUID entregadorId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate de,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate ate) {
        LocalDate fim = ate != null ? ate : LocalDate.now(relogio.withZone(FUSO_BRASIL));
        LocalDate inicio = de != null ? de : fim.minusDays(DIAS_PADRAO - 1L);
        return servico.listar(entregadorId, inicio, fim).stream().map(JornadaResponse::de).toList();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Busca uma jornada")
    JornadaResponse buscar(@IdEntregador UUID entregadorId, @PathVariable UUID id) {
        return JornadaResponse.de(servico.buscar(entregadorId, id));
    }

    @PostMapping
    @Operation(summary = "Abre uma jornada para uma data")
    ResponseEntity<JornadaResponse> abrir(@IdEntregador UUID entregadorId,
                                          @Valid @RequestBody JornadaRequest requisicao) {
        JornadaResponse criada = JornadaResponse.de(servico.abrir(entregadorId, requisicao.paraDominio()));
        return ResponseEntity.created(URI.create("/api/jornadas/" + criada.id())).body(criada);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Atualiza uma jornada", description = "Não altera o custo de corridas já registradas (RN08).")
    JornadaResponse atualizar(@IdEntregador UUID entregadorId, @PathVariable UUID id,
                              @Valid @RequestBody JornadaRequest requisicao) {
        return JornadaResponse.de(servico.atualizar(entregadorId, id, requisicao.paraDominio()));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Exclui a jornada com suas corridas e despesas")
    void excluir(@IdEntregador UUID entregadorId, @PathVariable UUID id) {
        servico.excluir(entregadorId, id);
    }
}
