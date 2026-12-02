import { BombaDisplay } from '../../components/BombaDisplay'
import { Superficie, ValorComSinal } from '../../components/ui'
import { formatarKm, formatarLitros, formatarMoeda } from '../../lib/formatar'
import type { ResumoFinanceiro } from '../../types/api'

/**
 * Resultado da jornada em duas partes: o visor da bomba mostra o combustível
 * (o que o sistema calculou), e o extrato mostra o dinheiro (o que sobrou).
 */
export function PlacarDoDia({ resumo }: { resumo: ResumoFinanceiro }) {
  return (
    <div className="grid gap-3 sm:grid-cols-2">
      <BombaDisplay
        legenda="Combustível estimado pelas corridas do dia"
        destaque={{
          rotulo: 'Combustível',
          unidade: 'R$',
          valor: resumo.custoCombustivel,
          casas: 2,
          inteiros: 3,
          acessivel: `Combustível: ${formatarMoeda(resumo.custoCombustivel)}`,
        }}
        leituras={[
          { rotulo: 'Km rodados', unidade: 'km', valor: resumo.distanciaKm, casas: 1, inteiros: 3, acessivel: formatarKm(resumo.distanciaKm) },
          { rotulo: 'Litros', unidade: 'L', valor: resumo.litros, casas: 2, inteiros: 2, acessivel: formatarLitros(resumo.litros) },
          { rotulo: 'Corridas', valor: resumo.quantidadeCorridas, casas: 0, inteiros: 3, acessivel: `${resumo.quantidadeCorridas} corridas` },
        ]}
      />
      <Extrato resumo={resumo} />
    </div>
  )
}

/** Recebido menos custos, no formato de um extrato. */
export function Extrato({ resumo, titulo = 'Lucro do dia' }: { resumo: ResumoFinanceiro; titulo?: string }) {
  return (
    <Superficie className="flex flex-col p-4">
      <dl className="grid gap-2.5">
        <LinhaExtrato rotulo="Recebido" valor={resumo.ganhos} />
        <LinhaExtrato rotulo="Combustível" valor={-resumo.custoCombustivel} />
        <LinhaExtrato rotulo="Desgaste do veículo" valor={-resumo.custoDesgaste} />
        <LinhaExtrato rotulo="Outras despesas" valor={-resumo.despesas} />
      </dl>
      <div className="mt-3 flex items-baseline justify-between gap-3 border-t-2 border-dashed border-linha pt-3">
        <span className="font-bold">{titulo}</span>
        <span className="text-2xl">
          <ValorComSinal valor={resumo.lucroLiquido}>{formatarMoeda(resumo.lucroLiquido)}</ValorComSinal>
        </span>
      </div>
      {resumo.custoPorKm != null && (
        <p className="mt-auto pt-3 text-sm text-asfalto-suave">
          Cada km rodado custou {formatarMoeda(resumo.custoPorKm)}
          {resumo.ganhoPorKm != null && resumo.ganhos > 0 && <> e rendeu {formatarMoeda(resumo.ganhoPorKm)}</>}.
        </p>
      )}
    </Superficie>
  )
}

function LinhaExtrato({ rotulo, valor }: { rotulo: string; valor: number }) {
  return (
    <div className="flex items-baseline justify-between gap-3">
      <dt className="text-asfalto-suave">{rotulo}</dt>
      <dd className="font-semibold">{valor === 0 ? formatarMoeda(0) : formatarMoeda(valor)}</dd>
    </div>
  )
}
