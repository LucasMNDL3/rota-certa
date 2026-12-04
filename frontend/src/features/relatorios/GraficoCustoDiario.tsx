import { Bar, BarChart, CartesianGrid, ResponsiveContainer, Tooltip, XAxis, YAxis } from 'recharts'
import { formatarDataCurta, formatarDiaMes, formatarKm, formatarMoeda } from '../../lib/formatar'
import type { ResumoPeriodo } from '../../types/api'

const COR_BARRA = '#ec671a'
const COR_GRADE = '#e1e2e5'
const COR_TEXTO = '#5b5d64'

interface PontoGrafico {
  data: string
  custo: number
  viagens: number
  km: number
}

/**
 * Custo das viagens por dia de saída. Uma série só: uma cor, sem legenda (o título diz o que é).
 * O tooltip e a tabela acessível trazem o valor exato, as viagens e os km.
 */
export function GraficoCustoDiario({ dias }: { dias: ResumoPeriodo['porDia'] }) {
  const pontos: PontoGrafico[] = dias.map((dia) => ({
    data: dia.data,
    custo: dia.resumo.total,
    viagens: dia.resumo.viagens,
    km: dia.resumo.km,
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
              axisLine={{ stroke: COR_TEXTO }}
              minTickGap={12}
            />
            <YAxis
              tickFormatter={(valor: number) => `R$ ${valor.toLocaleString('pt-BR', { maximumFractionDigits: 0 })}`}
              tick={{ fill: COR_TEXTO, fontSize: 12 }}
              tickLine={false}
              axisLine={false}
              width={72}
            />
            <Tooltip cursor={{ fill: 'rgba(34,36,42,0.06)' }} content={<DicaDoDia />} />
            <Bar dataKey="custo" fill={COR_BARRA} maxBarSize={24} radius={[4, 4, 0, 0]} isAnimationActive={false} />
          </BarChart>
        </ResponsiveContainer>
      </div>

      <figcaption className="sr-only">Custo das viagens por dia de saída no período</figcaption>
      <table className="sr-only">
        <caption>Custo por dia</caption>
        <thead>
          <tr>
            <th scope="col">Dia</th>
            <th scope="col">Custo</th>
            <th scope="col">Viagens</th>
            <th scope="col">Distância</th>
          </tr>
        </thead>
        <tbody>
          {pontos.map((ponto) => (
            <tr key={ponto.data}>
              <th scope="row">{formatarDataCurta(ponto.data)}</th>
              <td>{formatarMoeda(ponto.custo)}</td>
              <td>{ponto.viagens}</td>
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
        Custo: <strong>{formatarMoeda(ponto.custo)}</strong>
      </p>
      <p className="text-grafite-suave">
        {ponto.viagens} {ponto.viagens === 1 ? 'viagem' : 'viagens'}, {formatarKm(ponto.km)}
      </p>
    </div>
  )
}
