import { CircleCheck, CircleSlash } from 'lucide-react'
import type { ReactNode } from 'react'

export interface OpcaoRecurso {
  id: string
  titulo: string
  detalhe?: string
  /** Motivo de não poder ser escolhido (ocupado, afastado, CNH...). Vazio = livre */
  bloqueio?: string
  /** Sugestão: "Preferido de João", "Costuma usar o CR-01" */
  destaque?: string
}

interface Props {
  rotulo: string
  opcoes: OpcaoRecurso[]
  valor: string
  aoMudar: (id: string) => void
  erro?: string
  vazio: ReactNode
}

/**
 * Lista de escolha única que mostra, ao lado de cada opção, por que ela não pode ser usada no horário.
 * É o aviso antecipado de choque (RF07): o administrador vê o carro em uso antes de tentar salvar.
 */
export function EscolhaDeRecurso({ rotulo, opcoes, valor, aoMudar, erro, vazio }: Props) {
  return (
    <fieldset>
      <legend className="mb-1.5 text-sm font-semibold">{rotulo}</legend>
      {opcoes.length === 0 ? (
        vazio
      ) : (
        <div role="radiogroup" className={`grid gap-1.5 sm:grid-cols-2 xl:grid-cols-3 ${erro ? 'rounded-lg ring-2 ring-perigo/40' : ''}`}>
          {opcoes.map((opcao) => {
            const marcado = opcao.id === valor
            const bloqueado = Boolean(opcao.bloqueio)
            return (
              <button
                key={opcao.id}
                type="button"
                role="radio"
                aria-checked={marcado}
                aria-disabled={bloqueado && !marcado}
                onClick={() => !bloqueado && aoMudar(opcao.id)}
                className={`flex min-h-12 items-start gap-2 rounded-lg border px-2.5 py-2 text-left text-sm transition-colors ${
                  marcado
                    ? bloqueado
                      ? 'border-perigo bg-perigo-clara'
                      : 'border-marca bg-marca-clara'
                    : bloqueado
                      ? 'cursor-not-allowed border-dashed border-linha bg-fundo/60'
                      : 'border-linha bg-white hover:border-grafite-suave'
                }`}
              >
                {bloqueado ? (
                  <CircleSlash className="mt-px size-4 shrink-0 text-perigo" aria-hidden="true" />
                ) : (
                  <CircleCheck
                    className={`mt-px size-4 shrink-0 ${marcado ? 'text-marca' : 'text-linha-forte'}`}
                    aria-hidden="true"
                  />
                )}
                <span className="min-w-0">
                  <span className="flex flex-wrap items-center gap-x-1.5">
                    <span className={`font-bold ${bloqueado && !marcado ? 'text-grafite-suave' : ''}`}>{opcao.titulo}</span>
                    {opcao.destaque && !bloqueado && (
                      <span className="rounded-sm bg-marca-clara px-1 text-xs font-semibold text-marca-texto">{opcao.destaque}</span>
                    )}
                  </span>
                  {opcao.detalhe && <span className="block text-xs text-grafite-suave">{opcao.detalhe}</span>}
                  {opcao.bloqueio && <span className="block text-xs font-semibold text-perigo">{opcao.bloqueio}</span>}
                </span>
              </button>
            )
          })}
        </div>
      )}
      {erro && <p className="mt-1.5 text-sm text-perigo">{erro}</p>}
    </fieldset>
  )
}
