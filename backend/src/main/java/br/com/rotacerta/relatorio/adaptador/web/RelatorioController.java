package br.com.rotacerta.relatorio.adaptador.web;

import br.com.rotacerta.relatorio.aplicacao.RelatorioServico;
import br.com.rotacerta.relatorio.aplicacao.ResumoDoPeriodo;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/relatorios")
@Tag(name = "Relatórios", description = "Custos da frota por período")
class RelatorioController {

    private final RelatorioServico servico;

    RelatorioController(RelatorioServico servico) {
        this.servico = servico;
    }

    @GetMapping("/periodo")
    @Operation(summary = "Custos das viagens que saíram no período, com totais por veículo, motorista e dia",
            description = "Viagens canceladas não entram. Período de até 366 dias.")
    ResumoDoPeriodo periodo(@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate de,
                            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate ate) {
        return servico.resumoDoPeriodo(de, ate);
    }
}
