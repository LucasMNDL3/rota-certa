import { useQuery } from '@tanstack/react-query'
import { useState, type FormEvent } from 'react'
import { mensagemDeErro } from '../../api/cliente'
import { api, chaves } from '../../api/endpoints'
import { Aviso, Botao, Campo, Carregando, Opcoes, Superficie, Vazio } from '../../components/ui'
import { NOMES_PERIODO, intervaloDoPeriodo, type Periodo } from '../../lib/datas'
import {
  NOMES_CATEGORIA,
  formatarDiaMes,
  formatarDuracao,
  formatarKm,
  formatarLitros,
  formatarMoeda,
} from '../../lib/formatar'
import type { CategoriaDespesa, ResumoFinanceiro } from '../../types/api'
import { Extrato } from '../jornadas/PlacarDoDia'
import { GraficoLucroDiario } from './GraficoLucroDiario'

type EscolhaPeriodo = Periodo | 'personalizado'
const PERIODOS: EscolhaPeriodo[] = ['7d', '30d', 'mes', 'mes-passado', 'personalizado']

export function RelatoriosPage() {
  const [escolha, setEscolha] = useState<EscolhaPeriodo>('mes')
  const [personalizado, setPersonalizado] = useState(intervaloDoPeriodo('30d'))
  const intervalo = escolha === 'personalizado' ? personalizado : intervaloDoPeriodo(escolha)

  const periodo = useQuery({
    queryKey: chaves.periodo(intervalo.de, intervalo.ate),
    queryFn: () => api.relatorios.periodo(intervalo.de, intervalo.ate),
  })

  return (
    <div>
      <h1 className="text-3xl font-extrabold tracking-tight">Relatórios</h1>

      <div className="mt-5">
        <Opcoes
          rotulo="Período"
          opcoes={PERIODOS.map((p) => ({ valor: p, nome: p === 'personalizado' ? 'Escolher datas' : NOMES_PERIODO[p] }))}
          valor={escolha}
          aoMudar={setEscolha}
        />
      </div>
      {escolha === 'personalizado' && <FormIntervalo inicial={personalizado} aoAplicar={setPersonalizado} />}

      <p className="mt-4 text-sm text-asfalto-suave">
        De {formatarDiaMes(intervalo.de)} a {formatarDiaMes(intervalo.ate)}
      </p>

      {periodo.isPending ? (
        <Carregando />
      ) : periodo.isError ? (
        <div className="mt-4">
          <Aviso>{mensagemDeErro(periodo.error)}</Aviso>
        </div>
      ) : periodo.data.diasTrabalhados === 0 ? (
        <div className="mt-4">
          <Vazio titulo="Nada registrado no período" texto="Escolha outro período ou registre jornadas para ver o resultado aqui." />
        </div>
      ) : (
        <div className="mt-4 grid gap-6">
          <div className="grid gap-3 sm:grid-cols-2">
            <Extrato resumo={periodo.data.total} titulo="Lucro do período" />
            <Indicadores resumo={periodo.data.total} dias={periodo.data.diasTrabalhados} />
          </div>

          <section aria-labelledby="titulo-grafico">
            <h2 id="titulo-grafico" className="text-xl font-bold">
              Resultado por dia
            </h2>
            <Superficie className="mt-3 px-2 pb-2 pt-4">
              <GraficoLucroDiario dias={periodo.data.dias} />
            </Superficie>
          </section>

          <DespesasPorCategoria resumo={periodo.data.total} />
        </div>
      )}
    </div>
  )
}

function FormIntervalo({
  inicial,
  aoAplicar,
}: {
  inicial: { de: string; ate: string }
  aoAplicar: (intervalo: { de: string; ate: string }) => void
}) {
  const [de, setDe] = useState(inicial.de)
  const [ate, setAte] = useState(inicial.ate)
  const invalido = !de || !ate || de > ate

  function aplicar(evento: FormEvent) {
    evento.preventDefault()
    if (!invalido) aoAplicar({ de, ate })
  }

  return (
    <form onSubmit={aplicar} className="mt-4 grid grid-cols-2 items-start gap-3 sm:grid-cols-[1fr_1fr_auto]">
      <Campo rotulo="De" type="date" value={de} onChange={(e) => setDe(e.target.value)} />
      <Campo
        rotulo="Até"
        type="date"
        value={ate}
        onChange={(e) => setAte(e.target.value)}
        erro={de && ate && de > ate ? 'Deve ser depois do início.' : undefined}
      />
      <Botao type="submit" variante="secundario" disabled={invalido} className="col-span-2 sm:col-span-1 sm:mt-7">
        Aplicar
      </Botao>
    </form>
  )
}

function Indicadores({ resumo, dias }: { resumo: ResumoFinanceiro; dias: number }) {
  const linhas: [string, string][] = [
    ['Dias trabalhados', String(dias)],
    ['Corridas', String(resumo.quantidadeCorridas)],
    ['Km rodados', formatarKm(resumo.distanciaKm)],
    ['Combustível consumido', formatarLitros(resumo.litros)],
    ['Custo por km', resumo.custoPorKm != null ? formatarMoeda(resumo.custoPorKm) : 'sem km rodados'],
    ['Ganho por km', resumo.ganhoPorKm != null ? formatarMoeda(resumo.ganhoPorKm) : 'sem km rodados'],
  ]
  if (resumo.duracaoMinutos > 0) linhas.push(['Tempo em rota (estimado)', formatarDuracao(resumo.duracaoMinutos)])
  if (dias > 0) linhas.push(['Lucro médio por dia', formatarMoeda(resumo.lucroLiquido / dias)])

  return (
    <Superficie className="p-4">
      <dl className="grid gap-2.5">
        {linhas.map(([rotulo, valor]) => (
          <div key={rotulo} className="flex items-baseline justify-between gap-3">
            <dt className="text-asfalto-suave">{rotulo}</dt>
            <dd className="font-semibold">{valor}</dd>
          </div>
        ))}
      </dl>
    </Superficie>
  )
}

/** Barras horizontais em HTML: uma só cor, porque aqui a informação é tamanho, não identidade. */
function DespesasPorCategoria({ resumo }: { resumo: ResumoFinanceiro }) {
  const despesas = (Object.entries(resumo.despesasPorCategoria) as [CategoriaDespesa, number][]).map(
    ([categoria, valor]): [string, number] => [NOMES_CATEGORIA[categoria], valor],
  )
  const itens: [string, number][] = [
    ['Combustível', resumo.custoCombustivel] as [string, number],
    ['Desgaste do veículo', resumo.custoDesgaste] as [string, number],
    ...despesas,
  ]
    .filter(([, valor]) => valor > 0)
    .sort((a, b) => b[1] - a[1])

  if (itens.length === 0) return null
  const maior = itens[0][1]

  return (
    <section aria-labelledby="titulo-custos">
      <h2 id="titulo-custos" className="text-xl font-bold">
        Para onde foi o dinheiro
      </h2>
      <Superficie className="mt-3 p-4">
        <ul className="grid gap-3.5">
          {itens.map(([nome, valor]) => (
            <li key={nome}>
              <div className="flex items-baseline justify-between gap-3 text-sm">
                <span className="font-semibold">{nome}</span>
                <span>
                  {formatarMoeda(valor)}
                  <span className="ml-2 text-asfalto-suave">
                    {Math.round((valor / resumo.custoTotal) * 100)}%
                  </span>
                </span>
              </div>
              <div className="mt-1.5 h-2.5 rounded-full bg-concreto" aria-hidden="true">
                <div className="h-full rounded-full bg-asfalto-suave" style={{ width: `${Math.max((valor / maior) * 100, 2)}%` }} />
              </div>
            </li>
          ))}
        </ul>
      </Superficie>
    </section>
  )
}
