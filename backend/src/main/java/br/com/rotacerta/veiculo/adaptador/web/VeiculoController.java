package br.com.rotacerta.veiculo.adaptador.web;

import br.com.rotacerta.veiculo.adaptador.web.VeiculoDtos.SituacaoRequest;
import br.com.rotacerta.veiculo.adaptador.web.VeiculoDtos.VeiculoRequest;
import br.com.rotacerta.veiculo.adaptador.web.VeiculoDtos.VeiculoResponse;
import br.com.rotacerta.veiculo.aplicacao.VeiculoServico;
import br.com.rotacerta.veiculo.dominio.TabelaDeDesgaste;
import br.com.rotacerta.veiculo.dominio.Veiculo;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import java.time.Clock;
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
@Tag(name = "Veículos", description = "Frota: prefixo, lugares e consumo por combustível")
class VeiculoController {

    private final VeiculoServico servico;
    private final TabelaDeDesgaste tabelaDeDesgaste;
    private final Clock relogio;

    VeiculoController(VeiculoServico servico, TabelaDeDesgaste tabelaDeDesgaste, Clock relogio) {
        this.servico = servico;
        this.tabelaDeDesgaste = tabelaDeDesgaste;
        this.relogio = relogio;
    }

    private VeiculoResponse resposta(Veiculo veiculo) {
        return VeiculoResponse.de(veiculo, tabelaDeDesgaste, relogio.instant());
    }

    @GetMapping
    @Operation(summary = "Lista os veículos da frota, ordenados pelo prefixo")
    List<VeiculoResponse> listar(@RequestParam(defaultValue = "false") boolean incluirInativos) {
        return servico.listar(incluirInativos).stream().map(this::resposta).toList();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Busca um veículo")
    VeiculoResponse buscar(@PathVariable UUID id) {
        return resposta(servico.buscar(id));
    }

    @PostMapping
    @Operation(summary = "Cadastra um veículo")
    ResponseEntity<VeiculoResponse> cadastrar(@Valid @RequestBody VeiculoRequest requisicao) {
        VeiculoResponse criado = resposta(servico.cadastrar(requisicao.paraDominio()));
        return ResponseEntity.created(URI.create("/api/veiculos/" + criado.id())).body(criado);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Atualiza um veículo")
    VeiculoResponse atualizar(@PathVariable UUID id, @Valid @RequestBody VeiculoRequest requisicao) {
        return resposta(servico.atualizar(id, requisicao.paraDominio()));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Desativa um veículo", description = "Veículos não são apagados porque viagens antigas fazem referência a eles.")
    void desativar(@PathVariable UUID id) {
        servico.desativar(id);
    }

    @PostMapping("/{id}/reativacao")
    @Operation(summary = "Reativa um veículo desativado")
    VeiculoResponse reativar(@PathVariable UUID id) {
        return resposta(servico.reativar(id));
    }

    @PutMapping("/{id}/situacao")
    @Operation(summary = "Marca o veículo como em uso fora da agenda ou em manutenção, ou o libera",
            description = "Enquanto marcado, o veículo não entra em viagem que cruze o período, que vai de agora "
                    + "até a previsão de liberação (ou até ser liberado). Sem motivo, o veículo é liberado.")
    VeiculoResponse alterarSituacao(@PathVariable UUID id, @RequestBody SituacaoRequest requisicao) {
        return resposta(servico.alterarSituacao(id, requisicao.motivo(), requisicao.previsao()));
    }
}
