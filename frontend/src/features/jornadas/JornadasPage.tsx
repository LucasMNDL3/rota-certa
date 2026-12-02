import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { ChevronRight, Plus } from 'lucide-react'
import { useState } from 'react'
import { Link, useNavigate } from 'react-router'
import { mensagemDeErro } from '../../api/cliente'
import { api, chaves } from '../../api/endpoints'
import { Aviso, Botao, Carregando, Opcoes, Superficie, ValorComSinal, Vazio } from '../../components/ui'
import { NOMES_PERIODO, hojeIso, intervaloDoPeriodo, somarDias, type Periodo } from '../../lib/datas'
import { formatarDataCurta, formatarKm, formatarMoeda } from '../../lib/formatar'
import type { JornadaEntrada } from '../../types/api'
import { FormJornada } from './FormJornada'

const PERIODOS: Periodo[] = ['7d', '30d', 'mes', 'mes-passado']

/** Histórico de dias trabalhados com o resultado de cada um. */
export function JornadasPage() {
  const navigate = useNavigate()
  const queryClient = useQueryClient()
  const [periodo, setPeriodo] = useState<Periodo>('30d')
  const [abrindo, setAbrindo] = useState(false)
  const { de, ate } = intervaloDoPeriodo(periodo)

  const resumo = useQuery({ queryKey: chaves.periodo(de, ate), queryFn: () => api.relatorios.periodo(de, ate) })
  const veiculos = useQuery({ queryKey: chaves.veiculos(), queryFn: () => api.veiculos.listar() })

  const abrir = useMutation({
    mutationFn: (dados: JornadaEntrada) => api.jornadas.abrir(dados),
    onSuccess: async (jornada) => {
      await Promise.all([
        queryClient.invalidateQueries({ queryKey: chaves.todasJornadas }),
        queryClient.invalidateQueries({ queryKey: chaves.todosPeriodos }),
      ])
      navigate(`/jornadas/${jornada.id}`)
    },
  })

  const dias = resumo.data ? [...resumo.data.dias].reverse() : []

  return (
    <div>
      <div className="flex items-center justify-between gap-3">
        <h1 className="text-3xl font-extrabold tracking-tight">Jornadas</h1>
        {!abrindo && (
          <Botao variante="secundario" icone={<Plus className="size-4" aria-hidden="true" />} onClick={() => setAbrindo(true)}>
            Outro dia
          </Botao>
        )}
      </div>

      {abrindo && veiculos.data && (
        <Superficie className="mt-4 p-4">
          <p className="mb-4 font-semibold">Registrar um dia que já passou</p>
          <FormJornada
            veiculos={veiculos.data}
            padrao={{ data: somarDias(hojeIso(), -1), veiculoPadraoId: veiculos.data[0]?.id }}
            rotuloEnviar="Abrir jornada"
            enviando={abrir.isPending}
            aoEnviar={(dados) => abrir.mutate(dados)}
            aoCancelar={() => setAbrindo(false)}
          />
          {abrir.isError && (
            <div className="mt-3">
              <Aviso>{mensagemDeErro(abrir.error)}</Aviso>
            </div>
          )}
        </Superficie>
      )}

      <div className="mt-5">
        <Opcoes
          rotulo="Período"
          opcoes={PERIODOS.map((p) => ({ valor: p, nome: NOMES_PERIODO[p] }))}
          valor={periodo}
          aoMudar={setPeriodo}
        />
      </div>

      {resumo.isPending ? (
        <Carregando />
      ) : resumo.isError ? (
        <div className="mt-4">
          <Aviso>{mensagemDeErro(resumo.error)}</Aviso>
        </div>
      ) : dias.length === 0 ? (
        <div className="mt-5">
          <Vazio titulo="Nenhum dia trabalhado no período" texto="Abra a jornada de hoje na tela inicial ou registre um dia que já passou." />
        </div>
      ) : (
        <>
          <p className="mt-5 text-asfalto-suave">
            {resumo.data.diasTrabalhados} {resumo.data.diasTrabalhados === 1 ? 'dia' : 'dias'},{' '}
            {resumo.data.total.quantidadeCorridas} corridas, {formatarKm(resumo.data.total.distanciaKm)}. Lucro de{' '}
            <ValorComSinal valor={resumo.data.total.lucroLiquido}>{formatarMoeda(resumo.data.total.lucroLiquido)}</ValorComSinal>.
          </p>
          <ul className="mt-3 divide-y divide-linha rounded-xl border border-linha bg-white">
            {dias.map((dia) => (
              <li key={dia.jornadaId}>
                <Link
                  to={dia.data === hojeIso() ? '/' : `/jornadas/${dia.jornadaId}`}
                  className="flex min-h-16 items-center gap-3 px-4 py-3 hover:bg-concreto"
                >
                  <div className="min-w-0 flex-1">
                    <p className="font-semibold">{formatarDataCurta(dia.data)}</p>
                    <p className="text-sm text-asfalto-suave">
                      {dia.resumo.quantidadeCorridas} {dia.resumo.quantidadeCorridas === 1 ? 'corrida' : 'corridas'},{' '}
                      {formatarKm(dia.resumo.distanciaKm)}
                    </p>
                  </div>
                  <ValorComSinal valor={dia.resumo.lucroLiquido}>{formatarMoeda(dia.resumo.lucroLiquido)}</ValorComSinal>
                  <ChevronRight className="size-5 text-asfalto-suave" aria-hidden="true" />
                </Link>
              </li>
            ))}
          </ul>
        </>
      )}
    </div>
  )
}
