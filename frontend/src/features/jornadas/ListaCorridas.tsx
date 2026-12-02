import { useMutation, useQueryClient } from '@tanstack/react-query'
import { Pencil, Trash2 } from 'lucide-react'
import { useState } from 'react'
import { mensagemDeErro } from '../../api/cliente'
import { api, chaves } from '../../api/endpoints'
import { Aviso, Botao, Campo } from '../../components/ui'
import {
  NOMES_COMBUSTIVEL,
  enderecoCurto,
  formatarDuracao,
  formatarKm,
  formatarMoeda,
  formatarPrecoLitro,
  lerDecimal,
  paraCampo,
} from '../../lib/formatar'
import type { Corrida, TipoCombustivel, Veiculo } from '../../types/api'

interface Props {
  jornadaId: string
  combustivelJornada: TipoCombustivel
  corridas: Corrida[]
  veiculos: Veiculo[]
}

export function ListaCorridas({ jornadaId, combustivelJornada, corridas, veiculos }: Props) {
  const variosVeiculos = new Set(corridas.map((c) => c.veiculoId)).size > 1
  const apelidos = new Map(veiculos.map((v) => [v.id, v.apelido]))

  return (
    <ol className="divide-y divide-linha rounded-xl border border-linha bg-white">
      {corridas.map((corrida) => (
        <ItemCorrida
          key={corrida.id}
          jornadaId={jornadaId}
          corrida={corrida}
          veiculo={variosVeiculos ? apelidos.get(corrida.veiculoId) : undefined}
          outroCombustivel={corrida.combustivel !== combustivelJornada}
        />
      ))}
    </ol>
  )
}

function ItemCorrida({
  jornadaId,
  corrida,
  veiculo,
  outroCombustivel,
}: {
  jornadaId: string
  corrida: Corrida
  veiculo?: string
  outroCombustivel: boolean
}) {
  const queryClient = useQueryClient()
  const [editando, setEditando] = useState(false)
  const origem = enderecoCurto(corrida.origem?.endereco)
  const destino = enderecoCurto(corrida.destino?.endereco)

  const atualizarTudo = () =>
    Promise.all([
      queryClient.invalidateQueries({ queryKey: chaves.corridas(jornadaId) }),
      queryClient.invalidateQueries({ queryKey: chaves.resumoJornada(jornadaId) }),
      queryClient.invalidateQueries({ queryKey: chaves.todosPeriodos }),
    ])

  const excluir = useMutation({
    mutationFn: () => api.corridas.excluir(jornadaId, corrida.id!),
    onSuccess: atualizarTudo,
  })

  return (
    <li className="px-4 py-3.5">
      <div className="flex gap-3">
        {origem && destino ? (
          <span className="mt-1.5 flex flex-col items-center" aria-hidden="true">
            <span className="size-2.5 rounded-full border-2 border-asfalto-suave" />
            <span className="my-0.5 w-0.5 flex-1 bg-[repeating-linear-gradient(to_bottom,var(--color-asfalto-suave)_0_3px,transparent_3px_6px)]" />
            <span className="size-2.5 rounded-full bg-placa" />
          </span>
        ) : null}

        <div className="min-w-0 flex-1">
          {origem && destino ? (
            <>
              <p className="truncate font-semibold">
                <span className="sr-only">De </span>
                {origem}
              </p>
              <p className="truncate font-semibold">
                <span className="sr-only">para </span>
                {destino}
              </p>
            </>
          ) : (
            <p className="font-semibold">{origem ?? destino ?? 'Distância digitada'}</p>
          )}
          <p className="mt-1 flex flex-wrap gap-x-3 text-sm text-asfalto-suave">
            <span>{formatarKm(corrida.distanciaKm)}</span>
            {corrida.duracaoMinutos != null && <span>{formatarDuracao(corrida.duracaoMinutos)}</span>}
            {corrida.custoDesgaste > 0 && (
              <span>
                combustível {formatarMoeda(corrida.custoCombustivel)} + desgaste {formatarMoeda(corrida.custoDesgaste)}
              </span>
            )}
            {outroCombustivel && (
              <span>
                {NOMES_COMBUSTIVEL[corrida.combustivel]} a {formatarPrecoLitro(corrida.precoLitro)}
              </span>
            )}
            {corrida.plataforma && <span>{corrida.plataforma}</span>}
            {veiculo && <span>{veiculo}</span>}
          </p>
        </div>

        <div className="shrink-0 text-right">
          <p className="font-bold text-prejuizo">
            <span className="sr-only">Custo da corrida: </span>−{formatarMoeda(corrida.custoTotal)}
          </p>
          {corrida.valorRecebido != null ? (
            <p className="text-sm font-semibold text-placa">
              <span className="sr-only">Recebido: </span>+{formatarMoeda(corrida.valorRecebido)}
            </p>
          ) : (
            <p className="text-sm text-asfalto-suave">sem valor</p>
          )}
        </div>
      </div>

      <div className="mt-2 flex justify-end gap-1">
        <button
          type="button"
          onClick={() => setEditando((atual) => !atual)}
          aria-expanded={editando}
          className="flex min-h-10 items-center gap-1.5 rounded-lg px-3 text-sm font-semibold text-asfalto-suave hover:bg-black/5"
        >
          <Pencil className="size-4" aria-hidden="true" />
          Valor recebido
        </button>
        <button
          type="button"
          onClick={() => {
            if (window.confirm('Excluir esta corrida? O custo dela sai do resumo do dia.')) excluir.mutate()
          }}
          disabled={excluir.isPending}
          className="flex min-h-10 items-center gap-1.5 rounded-lg px-3 text-sm font-semibold text-prejuizo hover:bg-prejuizo-claro"
        >
          <Trash2 className="size-4" aria-hidden="true" />
          Excluir
        </button>
      </div>

      {excluir.isError && <Aviso>{mensagemDeErro(excluir.error)}</Aviso>}
      {editando && (
        <EditarValor jornadaId={jornadaId} corrida={corrida} aoTerminar={() => setEditando(false)} aoSalvar={atualizarTudo} />
      )}
    </li>
  )
}

function EditarValor({
  jornadaId,
  corrida,
  aoTerminar,
  aoSalvar,
}: {
  jornadaId: string
  corrida: Corrida
  aoTerminar: () => void
  aoSalvar: () => Promise<unknown>
}) {
  const [valor, setValor] = useState(paraCampo(corrida.valorRecebido))
  const [erro, setErro] = useState<string>()

  const salvar = useMutation({
    mutationFn: (valorRecebido: number | null) =>
      api.corridas.atualizarDetalhes(jornadaId, corrida.id!, {
        valorRecebido,
        plataforma: corrida.plataforma,
        observacao: corrida.observacao,
      }),
    onSuccess: async () => {
      await aoSalvar()
      aoTerminar()
    },
  })

  function enviar() {
    if (valor.trim() === '') return salvar.mutate(null)
    const numero = lerDecimal(valor)
    if (Number.isNaN(numero) || numero < 0) return setErro('Use só números, como 12,50.')
    salvar.mutate(numero)
  }

  return (
    <form
      className="mt-3 flex items-start gap-2 rounded-lg bg-concreto p-3"
      onSubmit={(evento) => {
        evento.preventDefault()
        enviar()
      }}
    >
      <Campo
        rotulo="Valor recebido"
        prefixo="R$"
        inputMode="decimal"
        className="flex-1"
        value={valor}
        onChange={(evento) => {
          setValor(evento.target.value)
          setErro(undefined)
        }}
        erro={erro ?? (salvar.isError ? mensagemDeErro(salvar.error) : undefined)}
        autoFocus
      />
      <Botao type="submit" carregando={salvar.isPending} className="mt-7">
        Salvar
      </Botao>
    </form>
  )
}
