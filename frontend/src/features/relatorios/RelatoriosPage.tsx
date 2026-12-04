import { useQuery } from '@tanstack/react-query'
import { useState, type FormEvent } from 'react'
import { mensagemDeErro } from '../../api/cliente'
import { api, chaves } from '../../api/endpoints'
import { Aviso, Botao, CabecalhoDePagina, Campo, Carregando, Opcoes, Superficie, Vazio } from '../../components/ui'
import { NOMES_PERIODO, intervaloDoPeriodo, type Periodo } from '../../lib/datas'
import { formatarDiaMes, formatarKm, formatarMoeda } from '../../lib/formatar'
import type { ResumoDeCustos } from '../../types/api'
import { GraficoCustoDiario } from './GraficoCustoDiario'

type EscolhaPeriodo = Periodo | 'personalizado'
const PERIODOS: EscolhaPeriodo[] = ['7d', '30d', 'mes', 'mes-passado', 'personalizado']

/** Custos da frota por período (RF16): totais, por veículo, por motorista e por dia. */
export function RelatoriosPage() {
  const [escolha, setEscolha] = useState<EscolhaPeriodo>('mes')
  const [personalizado, setPersonalizado] = useState(intervaloDoPeriodo('30d'))
  const intervalo = escolha === 'personalizado' ? personalizado : intervaloDoPeriodo(escolha)

  const periodo = useQuery({
    queryKey: chaves.periodo(intervalo.de, intervalo.ate),
    queryFn: () => api.relatorios.periodo(intervalo.de, intervalo.ate),
  })
  const veiculos = useQuery({ queryKey: chaves.veiculos(true), queryFn: () => api.veiculos.listar(true) })
  const motoristas = useQuery({ queryKey: chaves.motoristas(true), queryFn: () => api.motoristas.listar(true) })
  const prefixos = new Map((veiculos.data ?? []).map((v) => [v.id, v.prefixo]))
  const nomes = new Map((motoristas.data ?? []).map((m) => [m.id, m.nome]))

  return (
    <div>
      <CabecalhoDePagina titulo="Relatórios" descricao="Viagens que saíram no período. Canceladas não entram." />

      <div className="mt-5">
        <Opcoes
          rotulo="Período"
          opcoes={PERIODOS.map((p) => ({ valor: p, nome: p === 'personalizado' ? 'Escolher datas' : NOMES_PERIODO[p] }))}
          valor={escolha}
          aoMudar={setEscolha}
        />
      </div>
      {escolha === 'personalizado' && <FormIntervalo inicial={personalizado} aoAplicar={setPersonalizado} />}

      <p className="mt-4 text-sm text-grafite-suave">
        De {formatarDiaMes(intervalo.de)} a {formatarDiaMes(intervalo.ate)}
      </p>

      {periodo.isPending ? (
        <Carregando />
      ) : periodo.isError ? (
        <div className="mt-4">
          <Aviso>{mensagemDeErro(periodo.error)}</Aviso>
        </div>
      ) : periodo.data.total.viagens === 0 ? (
        <div className="mt-4">
          <Vazio titulo="Nenhuma viagem no período" texto="Escolha outro período ou agende viagens para ver os custos aqui." />
        </div>
      ) : (
        <div className="mt-4 grid gap-6">
          <div className="grid gap-3 lg:grid-cols-2">
            <Totais resumo={periodo.data.total} />
            <ParaOndeFoi resumo={periodo.data.total} />
          </div>

          <section aria-labelledby="titulo-grafico">
            <h2 id="titulo-grafico" className="text-xl font-bold">
              Custo por dia
            </h2>
            <Superficie className="mt-3 px-2 pb-2 pt-4">
              <GraficoCustoDiario dias={periodo.data.porDia} />
            </Superficie>
          </section>

          <div className="grid gap-6 lg:grid-cols-2">
            <Tabela
              titulo="Por veículo"
              rotuloLinha="Veículo"
              linhas={periodo.data.porVeiculo.map((item) => ({
                id: item.veiculoId,
                nome: prefixos.get(item.veiculoId) ?? 'Veículo',
                resumo: item.resumo,
              }))}
            />
            <Tabela
              titulo="Por motorista"
              rotuloLinha="Motorista"
              linhas={periodo.data.porMotorista.map((item) => ({
                id: item.motoristaId,
                nome: nomes.get(item.motoristaId) ?? 'Motorista',
                resumo: item.resumo,
              }))}
            />
          </div>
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
    <form onSubmit={aplicar} className="mt-4 grid max-w-xl grid-cols-2 items-start gap-3 sm:grid-cols-[1fr_1fr_auto]">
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

function Totais({ resumo }: { resumo: ResumoDeCustos }) {
  const linhas: [string, string][] = [
    ['Viagens', String(resumo.viagens)],
    ['Km rodados', formatarKm(resumo.km)],
    ['Passageiros transportados', String(resumo.passageiros)],
    ['Custo por km', formatarMoeda(resumo.custoPorKm)],
  ]
  return (
    <Superficie className="p-4">
      <p className="text-sm text-grafite-suave">Custo das viagens</p>
      <p className="text-4xl font-bold tracking-tight [font-stretch:112.5%]">{formatarMoeda(resumo.total)}</p>
      <dl className="mt-4 grid gap-2.5 border-t border-linha pt-3">
        {linhas.map(([rotulo, valor]) => (
          <div key={rotulo} className="flex items-baseline justify-between gap-3">
            <dt className="text-grafite-suave">{rotulo}</dt>
            <dd className="font-semibold">{valor}</dd>
          </div>
        ))}
      </dl>
    </Superficie>
  )
}

/** Barras horizontais em HTML: uma só cor, porque aqui a informação é tamanho, não identidade. */
function ParaOndeFoi({ resumo }: { resumo: ResumoDeCustos }) {
  const itens = (
    [
      ['Combustível', resumo.combustivel],
      ['Desgaste dos veículos', resumo.desgaste],
      ['Despesas', resumo.despesas],
    ] as [string, number][]
  )
    .filter(([, valor]) => valor > 0)
    .sort((a, b) => b[1] - a[1])
  const maior = itens[0]?.[1] ?? 1

  return (
    <Superficie className="p-4">
      <p className="font-bold">Para onde foi o dinheiro</p>
      <ul className="mt-3 grid gap-3.5">
        {itens.map(([nome, valor]) => (
          <li key={nome}>
            <div className="flex items-baseline justify-between gap-3 text-sm">
              <span className="font-semibold">{nome}</span>
              <span>
                {formatarMoeda(valor)}
                <span className="ml-2 text-grafite-suave">{Math.round((valor / resumo.total) * 100)}%</span>
              </span>
            </div>
            <div className="mt-1.5 h-2.5 rounded-full bg-fundo" aria-hidden="true">
              <div className="h-full rounded-full bg-grafite-suave" style={{ width: `${Math.max((valor / maior) * 100, 2)}%` }} />
            </div>
          </li>
        ))}
      </ul>
    </Superficie>
  )
}

function Tabela({
  titulo,
  rotuloLinha,
  linhas,
}: {
  titulo: string
  rotuloLinha: string
  linhas: { id: string; nome: string; resumo: ResumoDeCustos }[]
}) {
  return (
    <section aria-label={titulo}>
      <h2 className="text-xl font-bold">{titulo}</h2>
      <Superficie className="mt-3 overflow-x-auto">
        <table className="w-full text-sm">
          <thead>
            <tr className="border-b border-linha text-left text-grafite-suave">
              <th scope="col" className="px-3 py-2 font-semibold">
                {rotuloLinha}
              </th>
              <th scope="col" className="px-3 py-2 text-right font-semibold">
                Viagens
              </th>
              <th scope="col" className="px-3 py-2 text-right font-semibold">
                Km
              </th>
              <th scope="col" className="px-3 py-2 text-right font-semibold">
                Custo
              </th>
            </tr>
          </thead>
          <tbody>
            {linhas.map((linha) => (
              <tr key={linha.id} className="border-b border-linha last:border-b-0">
                <th scope="row" className="px-3 py-2 text-left font-semibold">
                  {linha.nome}
                </th>
                <td className="px-3 py-2 text-right">{linha.resumo.viagens}</td>
                <td className="px-3 py-2 text-right">{formatarKm(linha.resumo.km)}</td>
                <td className="px-3 py-2 text-right font-semibold">{formatarMoeda(linha.resumo.total)}</td>
              </tr>
            ))}
          </tbody>
        </table>
      </Superficie>
    </section>
  )
}
