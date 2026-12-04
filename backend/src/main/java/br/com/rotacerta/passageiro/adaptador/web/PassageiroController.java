package br.com.rotacerta.passageiro.adaptador.web;

import br.com.rotacerta.passageiro.aplicacao.PassageiroServico;
import br.com.rotacerta.passageiro.dominio.DadosPassageiro;
import br.com.rotacerta.passageiro.dominio.Passageiro;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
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
@RequestMapping("/api/passageiros")
@Tag(name = "Passageiros", description = "Cadastro das pessoas transportadas nas viagens")
class PassageiroController {

    private final PassageiroServico servico;

    PassageiroController(PassageiroServico servico) {
        this.servico = servico;
    }

    @GetMapping
    @Operation(summary = "Lista os passageiros, ordenados pelo nome")
    List<PassageiroResponse> listar(@RequestParam(defaultValue = "false") boolean incluirInativos) {
        return servico.listar(incluirInativos).stream().map(PassageiroResponse::de).toList();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Busca um passageiro")
    PassageiroResponse buscar(@PathVariable UUID id) {
        return PassageiroResponse.de(servico.buscar(id));
    }

    @PostMapping
    @Operation(summary = "Cadastra um passageiro")
    ResponseEntity<PassageiroResponse> cadastrar(@Valid @RequestBody PassageiroRequest requisicao) {
        PassageiroResponse criado = PassageiroResponse.de(servico.cadastrar(requisicao.paraDominio()));
        return ResponseEntity.created(URI.create("/api/passageiros/" + criado.id())).body(criado);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Atualiza um passageiro")
    PassageiroResponse atualizar(@PathVariable UUID id, @Valid @RequestBody PassageiroRequest requisicao) {
        return PassageiroResponse.de(servico.atualizar(id, requisicao.paraDominio()));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Desativa um passageiro",
            description = "Passageiros não são apagados porque viagens antigas fazem referência a eles.")
    void desativar(@PathVariable UUID id) {
        servico.desativar(id);
    }

    @PostMapping("/{id}/reativacao")
    @Operation(summary = "Reativa um passageiro desativado")
    PassageiroResponse reativar(@PathVariable UUID id) {
        return PassageiroResponse.de(servico.reativar(id));
    }

    record PassageiroRequest(
            @NotBlank(message = "Informe o nome do passageiro.") @Size(max = 120) String nome,
            @Size(max = 30) String documento,
            @Size(max = 20) String telefone) {

        DadosPassageiro paraDominio() {
            return new DadosPassageiro(nome, documento, telefone);
        }
    }

    record PassageiroResponse(UUID id, String nome, String documento, String telefone, boolean ativo) {

        static PassageiroResponse de(Passageiro passageiro) {
            return new PassageiroResponse(passageiro.id(), passageiro.nome(), passageiro.documento(),
                    passageiro.telefone(), passageiro.ativo());
        }
    }
}
