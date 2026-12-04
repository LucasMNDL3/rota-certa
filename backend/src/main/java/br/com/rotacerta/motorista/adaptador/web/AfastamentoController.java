package br.com.rotacerta.motorista.adaptador.web;

import br.com.rotacerta.motorista.aplicacao.AfastamentoServico;
import br.com.rotacerta.motorista.dominio.Afastamento;
import br.com.rotacerta.motorista.dominio.DadosAfastamento;
import br.com.rotacerta.motorista.dominio.TipoAfastamento;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.net.URI;
import java.time.LocalDate;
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
@RequestMapping("/api")
@Tag(name = "Afastamentos", description = "Férias, atestados, folgas e licenças dos motoristas")
class AfastamentoController {

    private final AfastamentoServico servico;

    AfastamentoController(AfastamentoServico servico) {
        this.servico = servico;
    }

    @GetMapping("/afastamentos")
    @Operation(summary = "Lista os afastamentos de todos os motoristas com algum dia no período")
    List<AfastamentoResponse> listarNoPeriodo(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate de,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate ate) {
        return servico.listarNoPeriodo(de, ate).stream().map(AfastamentoResponse::de).toList();
    }

    @GetMapping("/motoristas/{motoristaId}/afastamentos")
    @Operation(summary = "Lista os afastamentos do motorista, mais recentes primeiro")
    List<AfastamentoResponse> listarDoMotorista(@PathVariable UUID motoristaId) {
        return servico.listarDoMotorista(motoristaId).stream().map(AfastamentoResponse::de).toList();
    }

    @PostMapping("/motoristas/{motoristaId}/afastamentos")
    @Operation(summary = "Registra um afastamento",
            description = "Recusado com 409 se o motorista já estiver escalado em alguma viagem no período.")
    ResponseEntity<AfastamentoResponse> registrar(@PathVariable UUID motoristaId,
                                                  @Valid @RequestBody AfastamentoRequest requisicao) {
        AfastamentoResponse criado = AfastamentoResponse.de(servico.registrar(motoristaId, requisicao.paraDominio()));
        return ResponseEntity
                .created(URI.create("/api/motoristas/" + motoristaId + "/afastamentos/" + criado.id()))
                .body(criado);
    }

    @PutMapping("/motoristas/{motoristaId}/afastamentos/{id}")
    @Operation(summary = "Atualiza um afastamento")
    AfastamentoResponse atualizar(@PathVariable UUID motoristaId, @PathVariable UUID id,
                                  @Valid @RequestBody AfastamentoRequest requisicao) {
        return AfastamentoResponse.de(servico.atualizar(motoristaId, id, requisicao.paraDominio()));
    }

    @DeleteMapping("/motoristas/{motoristaId}/afastamentos/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Exclui um afastamento")
    void excluir(@PathVariable UUID motoristaId, @PathVariable UUID id) {
        servico.excluir(motoristaId, id);
    }

    record AfastamentoRequest(
            @NotNull(message = "Escolha o tipo do afastamento.") TipoAfastamento tipo,
            @NotNull(message = "Informe o primeiro dia.") LocalDate inicio,
            @NotNull(message = "Informe o último dia.") LocalDate fim,
            @Size(max = 300) String observacao) {

        DadosAfastamento paraDominio() {
            return new DadosAfastamento(tipo, inicio, fim, observacao);
        }
    }

    record AfastamentoResponse(UUID id, UUID motoristaId, TipoAfastamento tipo, LocalDate inicio, LocalDate fim,
                               String observacao) {

        static AfastamentoResponse de(Afastamento afastamento) {
            return new AfastamentoResponse(afastamento.id(), afastamento.motoristaId(), afastamento.tipo(),
                    afastamento.inicio(), afastamento.fim(), afastamento.observacao());
        }
    }
}
