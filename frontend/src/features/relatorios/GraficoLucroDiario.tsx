import { Bar, BarChart, CartesianGrid, Cell, ReferenceLine, ResponsiveContainer, Tooltip, XAxis, YAxis } from 'recharts'
import { formatarDataCurta, formatarDiaMes, formatarKm, formatarMoeda } from '../../lib/formatar'
import type { ResumoDia } from '../../types/api'

const COR_LUCRO = '#0a6b48'
const COR_PREJUIZO = '#c2361f'
const COR_GRADE = '#e2e6e3'
const COR_TEXTO = '#4a5056'

interface PontoGrafico {
  data: string
  lucro: number
  corridas: number
  km: number
}

/**
 * Lucro líquido por dia. A polaridade é codificada pela direção da barra (acima ou abaixo de zero)
 * e pela cor; o tooltip e a tabela acessível dizem "lucro" ou "prejuízo" por extenso.
 */
export function GraficoLucroDiario({ dias }: { dias: ResumoDia[] }) {
  const pontos: PontoGrafico[] = dias.map((dia) => ({
    data: dia.data,
    lucro: dia.resumo.lucroLiquido,
    corridas: dia.resumo.quantidadeCorridas,
    km: dia.resumo.distanciaKm,
  }))

  return (
    <figure>
      <div className="h-64" aria-hidden="true">
        <ResponsiveContainer width="100%" height="100%">
          <BarChart data={pontos} margin={{ top: 8, right: 4, bottom: 0, left: 4 }} barCategoryGap="20%">
            <CartesianGrid vertical={false} stroke={COR_GRADE} strokeWidth={1} />
            <XAxis
              dataKey="data"
              tickFormatter={formatarDiaMes}
              tick={{ fill: COR_TEXTO, fontSize: 12 }}
              tickLine={false}
              axisLine={false}
              minTickGap={12}
            />
            <YAxis
              tickFormatter={(valor: number) => `R$ ${valor.toLocaleString('pt-BR', { maximumFractionDigits: 0 })}`}
              tick={{ fill: COR_TEXTO, fontSize: 12 }}
              tickLine={false}
              axisLine={false}
              width={64}
            />
            <ReferenceLine y={0} stroke={COR_TEXTO} strokeWidth={1} />
            <Tooltip cursor={{ fill: 'rgba(34,38,42,0.06)' }} content={<DicaDoDia />} />
            <Bar dataKey="lucro" maxBarSize={24} radius={[4, 4, 0, 0]} isAnimationActive={false}>
              {pontos.map((ponto) => (
                <Cell key={ponto.data} fill={ponto.lucro < 0 ? COR_PREJUIZO : COR_LUCRO} />
              ))}
            </Bar>
          </BarChart>
        </ResponsiveContainer>
      </div>

      <figcaption className="sr-only">Lucro líquido por dia trabalhado no período</figcaption>
      <table className="sr-only">
        <caption>Lucro líquido por dia</caption>
        <thead>
          <tr>
            <th scope="col">Dia</th>
            <th scope="col">Resultado</th>
            <th scope="col">Corridas</th>
            <th scope="col">Distância</th>
          </tr>
        </thead>
        <tbody>
          {pontos.map((ponto) => (
            <tr key={ponto.data}>
              <th scope="row">{formatarDataCurta(ponto.data)}</th>
              <td>
                {ponto.lucro < 0 ? 'Prejuízo de ' : 'Lucro de '}
                {formatarMoeda(Math.abs(ponto.lucro))}
              </td>
              <td>{ponto.corridas}</td>
              <td>{formatarKm(ponto.km)}</td>
            </tr>
          ))}
        </tbody>
      </table>
    </figure>
  )
}

interface PropsDica {
  active?: boolean
  payload?: { payload: PontoGrafico }[]
}

function DicaDoDia({ active, payload }: PropsDica) {
  if (!active || !payload?.length) return null
  const ponto = payload[0].payload
  return (
    <div className="rounded-lg border border-linha bg-white px-3 py-2 text-sm shadow-[0_8px_24px_rgba(34,38,42,0.16)]">
      <p className="font-semibold">{formatarDataCurta(ponto.data)}</p>
      <p>
        {ponto.lucro < 0 ? 'Prejuízo' : 'Lucro'}: <strong>{formatarMoeda(Math.abs(ponto.lucro))}</strong>
      </p>
      <p className="text-asfalto-suave">
        {ponto.corridas} {ponto.corridas === 1 ? 'corrida' : 'corridas'}, {formatarKm(ponto.km)}
      </p>
    </div>
  )
}
