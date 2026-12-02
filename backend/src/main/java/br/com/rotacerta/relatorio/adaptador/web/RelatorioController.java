package br.com.rotacerta.relatorio.adaptador.web;

import br.com.rotacerta.compartilhado.seguranca.IdEntregador;
import br.com.rotacerta.despesa.dominio.CategoriaDespesa;
import br.com.rotacerta.relatorio.aplicacao.RelatorioServico;
import br.com.rotacerta.relatorio.aplicacao.RelatorioServico.ResumoDaJornada;
import br.com.rotacerta.relatorio.aplicacao.RelatorioServico.ResumoDoPeriodo;
import br.com.rotacerta.relatorio.dominio.ResumoDiario;
import br.com.rotacerta.relatorio.dominio.ResumoFinanceiro;
import br.com.rotacerta.veiculo.dominio.TipoCombustivel;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/relatorios")
@Tag(name = "Relatórios", description = "Resultados consolidados por jornada e por período")
class RelatorioController {

    private static final ZoneId FUSO_BRASIL = ZoneId.of("America/Sao_Paulo");
    private static final int DIAS_PADRAO = 30;

    private final RelatorioServico servico;
    private final Clock relogio;

    RelatorioController(RelatorioServico servico, Clock relogio) {
        this.servico = servico;
        this.relogio = relogio;
    }

    @GetMapping("/jornadas/{jornadaId}")
    @Operation(summary = "Resumo financeiro de uma jornada")
    ResumoJornadaResponse jornada(@IdEntregador UUID entregadorId, @PathVariable UUID jornadaId) {
        return ResumoJornadaResponse.de(servico.resumoDaJornada(entregadorId, jornadaId));
    }

    @GetMapping("/periodo")
    @Operation(summary = "Resumo financeiro de um período, com totais e evolução por dia",
            description = "Sem parâmetros, usa os últimos 30 dias. Máximo de 366 dias.")
    ResumoPeriodoResponse periodo(
            @IdEntregador UUID entregadorId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate de,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate ate) {
        LocalDate fim = ate != null ? ate : LocalDate.now(relogio.withZone(FUSO_BRASIL));
        LocalDate inicio = de != null ? de : fim.minusDays(DIAS_PADRAO - 1L);
        return ResumoPeriodoResponse.de(servico.resumoDoPeriodo(entregadorId, inicio, fim));
    }

    record ResumoFinanceiroResponse(
            int quantidadeCorridas,
            BigDecimal distanciaKm,
            int duracaoMinutos,
            BigDecimal litros,
            BigDecimal custoCombustivel,
            BigDecimal custoDesgaste,
            BigDecimal despesas,
            Map<CategoriaDespesa, BigDecimal> despesasPorCategoria,
            BigDecimal custoTotal,
            BigDecimal ganhos,
            BigDecimal lucroLiquido,
            BigDecimal custoPorKm,
            BigDecimal ganhoPorKm) {

        static ResumoFinanceiroResponse de(ResumoFinanceiro resumo) {
            return new ResumoFinanceiroResponse(resumo.quantidadeCorridas(), resumo.distanciaKm(),
                    resumo.duracaoMinutos(), resumo.litros(), resumo.custoCombustivel(), resumo.custoDesgaste(),
                    resumo.despesas(),
                    resumo.despesasPorCategoria(), resumo.custoTotal(), resumo.ganhos(), resumo.lucroLiquido(),
                    resumo.custoPorKm(), resumo.ganhoPorKm());
        }
    }

    record ResumoJornadaResponse(UUID jornadaId, LocalDate data, TipoCombustivel combustivel, BigDecimal precoLitro,
                                 ResumoFinanceiroResponse resumo) {

        static ResumoJornadaResponse de(ResumoDaJornada resumoDaJornada) {
            var jornada = resumoDaJornada.jornada();
            return new ResumoJornadaResponse(jornada.id(), jornada.data(), jornada.combustivel(),
                    jornada.precoLitro(), ResumoFinanceiroResponse.de(resumoDaJornada.resumo()));
        }
    }

    record DiaResponse(LocalDate data, UUID jornadaId, ResumoFinanceiroResponse resumo) {

        static DiaResponse de(ResumoDiario dia) {
            return new DiaResponse(dia.data(), dia.jornadaId(), ResumoFinanceiroResponse.de(dia.resumo()));
        }
    }

    record ResumoPeriodoResponse(LocalDate de, LocalDate ate, int diasTrabalhados, ResumoFinanceiroResponse total,
                                 List<DiaResponse> dias) {

        static ResumoPeriodoResponse de(ResumoDoPeriodo periodo) {
            return new ResumoPeriodoResponse(periodo.de(), periodo.ate(), periodo.diasTrabalhados(),
                    ResumoFinanceiroResponse.de(periodo.total()),
                    periodo.dias().stream().map(DiaResponse::de).toList());
        }
    }
}
