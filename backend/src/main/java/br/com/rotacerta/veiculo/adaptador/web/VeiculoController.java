package br.com.rotacerta.veiculo.adaptador.web;

import br.com.rotacerta.compartilhado.seguranca.IdEntregador;
import br.com.rotacerta.veiculo.adaptador.web.VeiculoDtos.VeiculoRequest;
import br.com.rotacerta.veiculo.adaptador.web.VeiculoDtos.VeiculoResponse;
import br.com.rotacerta.veiculo.aplicacao.VeiculoServico;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/veiculos")
@Tag(name = "Veículos", description = "Cadastro de veículos e consumo por combustível")
class VeiculoController {

    private final VeiculoServico servico;

    VeiculoController(VeiculoServico servico) {
        this.servico = servico;
    }

    @GetMapping
    @Operation(summary = "Lista os veículos do entregador")
    List<VeiculoResponse> listar(@IdEntregador UUID entregadorId,
                                 @RequestParam(defaultValue = "false") boolean incluirInativos) {
        return servico.listar(entregadorId, incluirInativos).stream().map(VeiculoResponse::de).toList();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Busca um veículo")
    VeiculoResponse buscar(@IdEntregador UUID entregadorId, @PathVariable UUID id) {
        return VeiculoResponse.de(servico.buscar(entregadorId, id));
    }

    @PostMapping
    @Operation(summary = "Cadastra um veículo")
    ResponseEntity<VeiculoResponse> cadastrar(@IdEntregador UUID entregadorId,
                                              @Valid @RequestBody VeiculoRequest requisicao) {
        VeiculoResponse criado = VeiculoResponse.de(servico.cadastrar(entregadorId, requisicao.paraDominio()));
        return ResponseEntity.created(URI.create("/api/veiculos/" + criado.id())).body(criado);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Atualiza um veículo")
    VeiculoResponse atualizar(@IdEntregador UUID entregadorId, @PathVariable UUID id,
                              @Valid @RequestBody VeiculoRequest requisicao) {
        return VeiculoResponse.de(servico.atualizar(entregadorId, id, requisicao.paraDominio()));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Desativa um veículo", description = "Veículos não são apagados porque corridas antigas fazem referência a eles (RN09).")
    void desativar(@IdEntregador UUID entregadorId, @PathVariable UUID id) {
        servico.desativar(entregadorId, id);
    }

    @PostMapping("/{id}/reativacao")
    @Operation(summary = "Reativa um veículo desativado")
    VeiculoResponse reativar(@IdEntregador UUID entregadorId, @PathVariable UUID id) {
        return VeiculoResponse.de(servico.reativar(entregadorId, id));
    }
}
