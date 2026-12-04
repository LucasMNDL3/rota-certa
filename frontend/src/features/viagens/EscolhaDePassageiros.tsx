import { useMutation, useQueryClient } from '@tanstack/react-query'
import { Search, UserPlus, X } from 'lucide-react'
import { useMemo, useState } from 'react'
import { mensagemDeErro } from '../../api/cliente'
import { api, chaves } from '../../api/endpoints'
import { Aviso, Botao } from '../../components/ui'
import { normalizarBusca } from '../../lib/texto'
import type { Passageiro } from '../../types/api'

interface Props {
  passageiros: Passageiro[]
  selecionados: string[]
  aoMudar: (ids: string[]) => void
  /** Motivo de cada passageiro ocupado no horário, por id */
  ocupados: Map<string, string>
  lugares: number | null
}

/**
 * Escolha de passageiros com busca, lotação do veículo e cadastro rápido (só o nome).
 * Passageiros já em outra viagem no horário aparecem bloqueados, com o motivo.
 */
export function EscolhaDePassageiros({ passageiros, selecionados, aoMudar, ocupados, lugares }: Props) {
  const queryClient = useQueryClient()
  const [busca, setBusca] = useState('')
  const porId = useMemo(() => new Map(passageiros.map((p) => [p.id, p])), [passageiros])
  const lotado = lugares !== null && selecionados.length >= lugares
  const passou = lugares !== null && selecionados.length > lugares

  const cadastrar = useMutation({
    mutationFn: (nome: string) => api.passageiros.cadastrar({ nome, documento: null, telefone: null }),
    onSuccess: async (novo) => {
      await queryClient.invalidateQueries({ queryKey: chaves.todosPassageiros })
      aoMudar([...selecionados, novo.id])
      setBusca('')
    },
  })

  const termo = normalizarBusca(busca)
  const resultados = termo
    ? passageiros
        .filter((p) => !selecionados.includes(p.id))
        .filter((p) => normalizarBusca(p.nome).includes(termo) || (p.documento ?? '').toLowerCase().includes(termo))
        .slice(0, 8)
    : []
  const existeExato = passageiros.some((p) => normalizarBusca(p.nome) === termo)

  return (
    <fieldset>
      <legend className="flex w-full items-baseline justify-between gap-3 text-sm font-semibold">
        <span>Passageiros</span>
        {lugares !== null && (
          <span className={passou ? 'text-prejuizo' : 'font-normal text-asfalto-suave'}>
            {selecionados.length} de {lugares} {lugares === 1 ? 'lugar' : 'lugares'}
          </span>
        )}
      </legend>

      {selecionados.length > 0 && (
        <ul className="mt-2 flex flex-wrap gap-2">
          {selecionados.map((id) => {
            const passageiro = porId.get(id)
            const ocupado = ocupados.get(id)
            return (
              <li
                key={id}
                className={`flex min-h-10 items-center gap-1 rounded-full border pl-3 pr-1 text-sm font-semibold ${
                  ocupado ? 'border-prejuizo bg-prejuizo-claro text-prejuizo' : 'border-placa/40 bg-placa-clara text-placa-escura'
                }`}
                title={ocupado}
              >
                {passageiro?.nome ?? 'Passageiro'}
                {ocupado && <span className="sr-only">: {ocupado}</span>}
                <button
                  type="button"
                  aria-label={`Tirar ${passageiro?.nome ?? 'passageiro'} da viagem`}
                  onClick={() => aoMudar(selecionados.filter((s) => s !== id))}
                  className="flex size-8 items-center justify-center rounded-full hover:bg-black/10"
                >
                  <X className="size-4" aria-hidden="true" />
                </button>
              </li>
            )
          })}
        </ul>
      )}
      {selecionados.some((id) => ocupados.has(id)) && (
        <p className="mt-2 text-sm text-prejuizo">
          {selecionados
            .filter((id) => ocupados.has(id))
            .map((id) => `${porId.get(id)?.nome}: ${ocupados.get(id)}`)
            .join('. ')}
        </p>
      )}

      <div className="relative mt-2">
        <label className="flex min-h-12 items-center rounded-lg border border-linha bg-white focus-within:border-placa focus-within:ring-2 focus-within:ring-placa/20">
          <Search className="ml-3 size-5 shrink-0 text-asfalto-suave" aria-hidden="true" />
          <span className="sr-only">Buscar passageiro para adicionar</span>
          <input
            type="search"
            value={busca}
            onChange={(evento) => setBusca(evento.target.value)}
            placeholder={lotado ? 'Veículo lotado' : 'Buscar passageiro pelo nome ou documento'}
            className="h-12 w-full min-w-0 bg-transparent px-2.5 text-base outline-none placeholder:text-asfalto-suave/60"
          />
        </label>
        {termo && (
          <ul className="mt-1 overflow-hidden rounded-lg border border-linha bg-white">
            {resultados.map((passageiro) => {
              const ocupado = ocupados.get(passageiro.id)
              return (
                <li key={passageiro.id} className="border-b border-linha last:border-b-0">
                  <button
                    type="button"
                    disabled={Boolean(ocupado)}
                    onClick={() => {
                      aoMudar([...selecionados, passageiro.id])
                      setBusca('')
                    }}
                    className="flex w-full flex-col items-start px-3 py-2.5 text-left hover:bg-concreto disabled:cursor-not-allowed disabled:bg-concreto/60"
                  >
                    <span className={`font-semibold ${ocupado ? 'text-asfalto-suave' : ''}`}>{passageiro.nome}</span>
                    {ocupado ? (
                      <span className="text-sm font-semibold text-prejuizo">{ocupado}</span>
                    ) : (
                      passageiro.documento && <span className="text-sm text-asfalto-suave">Doc. {passageiro.documento}</span>
                    )}
                  </button>
                </li>
              )
            })}
            {!existeExato && (
              <li>
                <Botao
                  variante="discreto"
                  largo
                  className="justify-start rounded-none"
                  carregando={cadastrar.isPending}
                  icone={<UserPlus className="size-4" aria-hidden="true" />}
                  onClick={() => cadastrar.mutate(busca.trim())}
                >
                  Cadastrar "{busca.trim()}" e adicionar
                </Botao>
              </li>
            )}
          </ul>
        )}
      </div>
      {cadastrar.isError && (
        <div className="mt-2">
          <Aviso>{mensagemDeErro(cadastrar.error)}</Aviso>
        </div>
      )}
    </fieldset>
  )
}
