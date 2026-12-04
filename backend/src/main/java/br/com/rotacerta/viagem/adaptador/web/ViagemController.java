package br.com.rotacerta.viagem.adaptador.web;

import br.com.rotacerta.viagem.adaptador.web.ViagemDtos.CancelamentoRequest;
import br.com.rotacerta.viagem.adaptador.web.ViagemDtos.EscalaRequest;
import br.com.rotacerta.viagem.adaptador.web.ViagemDtos.OcupacaoResponse;
import br.com.rotacerta.viagem.adaptador.web.ViagemDtos.ProximaPortariaResponse;
import br.com.rotacerta.viagem.adaptador.web.ViagemDtos.ViagemRequest;
import br.com.rotacerta.viagem.adaptador.web.ViagemDtos.ViagemResponse;
import br.com.rotacerta.viagem.aplicacao.ConsultaDeViagens;
import br.com.rotacerta.viagem.aplicacao.FiltroDeViagens;
import br.com.rotacerta.viagem.aplicacao.ViagemServico;
import br.com.rotacerta.viagem.dominio.Viagem;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/viagens")
@Tag(name = "Viagens", description = "Agenda de viagens sem choque de horário, com percurso e custo")
class ViagemController {

    private final ViagemServico servico;
    private final ConsultaDeViagens consulta;

    ViagemController(ViagemServico servico, ConsultaDeViagens consulta) {
        this.servico = servico;
        this.consulta = consulta;
    }

    @GetMapping
    @Operation(summary = "Lista as viagens com algum horário no período (agenda)",
            description = "Filtros opcionais por veículo, motorista e passageiro. Período de até 366 dias.")
    List<ViagemResponse> listar(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate de,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate ate,
            @RequestParam(required = false) UUID veiculoId,
            @RequestParam(required = false) UUID motoristaId,
            @RequestParam(required = false) UUID passageiroId,
            @RequestParam(defaultValue = "false") boolean incluirCanceladas) {
        List<Viagem> viagens = servico.listar(
                new FiltroDeViagens(de, ate, veiculoId, motoristaId, passageiroId, incluirCanceladas));
        return consulta.detalhar(viagens).stream().map(ViagemResponse::de).toList();
    }

    @GetMapping("/disponibilidade")
    @Operation(summary = "Informa quem está ocupado num horário",
            description = "Veículos, motoristas e passageiros em outras viagens, e motoristas afastados. "
                    + "Use `ignorar` com o id da viagem que está sendo editada.")
    List<OcupacaoResponse> disponibilidade(@RequestParam Instant saida, @RequestParam Instant retorno,
                                           @RequestParam(required = false) UUID ignorar) {
        return servico.disponibilidade(Viagem.periodoDe(saida, retorno), ignorar).stream()
                .map(OcupacaoResponse::de).toList();
    }

    @GetMapping("/proxima-portaria")
    @Operation(summary = "Sugere o número da próxima portaria",
            description = "O maior número de portaria já usado mais um. Portarias com letras ou barra ficam de fora.")
    ProximaPortariaResponse proximaPortaria() {
        return new ProximaPortariaResponse(servico.proximaPortaria());
    }

    @PostMapping("/simulacao")
    @Operation(summary = "Calcula percurso e custo sem salvar",
            description = "Não confere a agenda: os choques de horário aparecem ao salvar ou na disponibilidade.")
    ViagemResponse simular(@Valid @RequestBody ViagemRequest requisicao) {
        return ViagemResponse.de(consulta.detalharSimulacao(servico.simular(requisicao.paraComando())));
    }

    @PostMapping
    @Operation(summary = "Agenda uma viagem",
            description = "Recusada com 409 e a lista `choques` se veículo, motorista ou passageiro já estiverem "
                    + "ocupados no horário, ou se o motorista estiver afastado.")
    ResponseEntity<ViagemResponse> agendar(@Valid @RequestBody ViagemRequest requisicao) {
        ViagemResponse criada = ViagemResponse.de(consulta.detalhar(servico.agendar(requisicao.paraComando())));
        return ResponseEntity.created(URI.create("/api/viagens/" + criada.id())).body(criada);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Busca uma viagem com passageiros, despesas e custos")
    ViagemResponse buscar(@PathVariable UUID id) {
        return ViagemResponse.de(consulta.detalhar(servico.buscar(id)));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Altera uma viagem", description = "Recalcula o custo e confere a agenda de novo.")
    ViagemResponse alterar(@PathVariable UUID id, @Valid @RequestBody ViagemRequest requisicao) {
        return ViagemResponse.de(consulta.detalhar(servico.alterar(id, requisicao.paraComando())));
    }

    @PatchMapping("/{id}/escala")
    @Operation(summary = "Troca o veículo e/ou o motorista da viagem",
            description = "Mantém locais, horários, combustível e preço, e confere a agenda de novo. "
                    + "Recusada com 409 e a lista `choques` como numa edição.")
    ViagemResponse trocarEscala(@PathVariable UUID id, @RequestBody EscalaRequest requisicao) {
        return ViagemResponse.de(consulta.detalhar(
                servico.trocarEscala(id, requisicao.veiculoId(), requisicao.motoristaId())));
    }

    @PostMapping("/{id}/retorno")
    @Operation(summary = "Registra que o veículo voltou agora",
            description = "Só para viagem em andamento: o retorno passa a ser agora e o horário seguinte fica livre.")
    ViagemResponse registrarRetorno(@PathVariable UUID id) {
        return ViagemResponse.de(consulta.detalhar(servico.registrarRetorno(id)));
    }

    @PostMapping("/{id}/cancelamento")
    @Operation(summary = "Cancela uma viagem",
            description = "A viagem fica no histórico e libera o veículo, o motorista e os passageiros.")
    ViagemResponse cancelar(@PathVariable UUID id, @Valid @RequestBody(required = false) CancelamentoRequest requisicao) {
        String motivo = requisicao == null ? null : requisicao.motivo();
        return ViagemResponse.de(consulta.detalhar(servico.cancelar(id, motivo)));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Exclui uma viagem e as despesas dela")
    void excluir(@PathVariable UUID id) {
        servico.excluir(id);
    }
}
