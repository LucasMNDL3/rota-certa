package br.com.rotacerta.motorista.adaptador.web;

import br.com.rotacerta.motorista.aplicacao.MotoristaServico;
import br.com.rotacerta.motorista.dominio.DadosMotorista;
import br.com.rotacerta.motorista.dominio.Motorista;
import br.com.rotacerta.veiculo.dominio.CategoriaCnh;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.net.URI;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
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
@RequestMapping("/api/motoristas")
@Tag(name = "Motoristas", description = "Cadastro de motoristas e da CNH")
class MotoristaController {

    private final MotoristaServico servico;

    MotoristaController(MotoristaServico servico) {
        this.servico = servico;
    }

    @GetMapping
    @Operation(summary = "Lista os motoristas, ordenados pelo nome")
    List<MotoristaResponse> listar(@RequestParam(defaultValue = "false") boolean incluirInativos) {
        Map<UUID, UUID> maisUsados = servico.veiculosMaisUsados();
        return servico.listar(incluirInativos).stream()
                .map(motorista -> MotoristaResponse.de(motorista, maisUsados.get(motorista.id())))
                .toList();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Busca um motorista")
    MotoristaResponse buscar(@PathVariable UUID id) {
        return resposta(servico.buscar(id));
    }

    @PostMapping
    @Operation(summary = "Cadastra um motorista")
    ResponseEntity<MotoristaResponse> cadastrar(@Valid @RequestBody MotoristaRequest requisicao) {
        MotoristaResponse criado = resposta(servico.cadastrar(requisicao.paraDominio()));
        return ResponseEntity.created(URI.create("/api/motoristas/" + criado.id())).body(criado);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Atualiza um motorista")
    MotoristaResponse atualizar(@PathVariable UUID id, @Valid @RequestBody MotoristaRequest requisicao) {
        return resposta(servico.atualizar(id, requisicao.paraDominio()));
    }

    @PutMapping("/{id}/veiculo-preferido")
    @Operation(summary = "Define o veículo que o motorista costuma usar",
            description = "É só uma sugestão ao agendar: não reserva o veículo. Envie `veiculoId` nulo para tirar.")
    MotoristaResponse definirVeiculoPreferido(@PathVariable UUID id, @RequestBody VeiculoPreferidoRequest requisicao) {
        return resposta(servico.definirVeiculoPreferido(id, requisicao.veiculoId()));
    }

    private MotoristaResponse resposta(Motorista motorista) {
        return MotoristaResponse.de(motorista, servico.veiculosMaisUsados().get(motorista.id()));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Desativa um motorista",
            description = "Motoristas não são apagados porque viagens antigas fazem referência a eles.")
    void desativar(@PathVariable UUID id) {
        servico.desativar(id);
    }

    @PostMapping("/{id}/reativacao")
    @Operation(summary = "Reativa um motorista desativado")
    MotoristaResponse reativar(@PathVariable UUID id) {
        return resposta(servico.reativar(id));
    }

    record MotoristaRequest(
            @NotBlank(message = "Informe o nome do motorista.") @Size(max = 120) String nome,
            @Size(max = 20) String telefone,
            @NotNull(message = "Escolha a categoria da CNH.") CategoriaCnh categoriaCnh,
            @NotNull(message = "Informe a validade da CNH.") LocalDate validadeCnh) {

        DadosMotorista paraDominio() {
            return new DadosMotorista(nome, telefone, categoriaCnh, validadeCnh);
        }
    }

    record VeiculoPreferidoRequest(@Schema(description = "Veículo ativo; nulo tira a preferência") UUID veiculoId) {
    }

    record MotoristaResponse(
            UUID id, String nome, String telefone, CategoriaCnh categoriaCnh, LocalDate validadeCnh, boolean ativo,
            @Schema(description = "Veículo que o motorista costuma usar, escolhido pelo administrador")
            UUID veiculoPreferidoId,
            @Schema(description = "Veículo ativo com mais viagens do motorista nos últimos 90 dias")
            UUID veiculoMaisUsadoId) {

        static MotoristaResponse de(Motorista motorista, UUID veiculoMaisUsadoId) {
            return new MotoristaResponse(motorista.id(), motorista.nome(), motorista.telefone(),
                    motorista.categoriaCnh(), motorista.validadeCnh(), motorista.ativo(),
                    motorista.veiculoPreferidoId().orElse(null), veiculoMaisUsadoId);
        }
    }
}
