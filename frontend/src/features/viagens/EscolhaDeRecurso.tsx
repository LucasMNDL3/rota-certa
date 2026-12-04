import { CircleCheck, CircleSlash } from 'lucide-react'
import type { ReactNode } from 'react'

export interface OpcaoRecurso {
  id: string
  titulo: string
  detalhe?: string
  /** Motivo de não poder ser escolhido (ocupado, afastado, CNH...). Vazio = livre */
  bloqueio?: string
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
        <div role="radiogroup" className={`grid gap-2 sm:grid-cols-2 ${erro ? 'rounded-lg ring-2 ring-prejuizo/40' : ''}`}>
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
                className={`flex min-h-14 items-start gap-2.5 rounded-lg border px-3 py-2.5 text-left transition-colors ${
                  marcado
                    ? bloqueado
                      ? 'border-prejuizo bg-prejuizo-claro'
                      : 'border-placa bg-placa-clara'
                    : bloqueado
                      ? 'cursor-not-allowed border-dashed border-linha bg-concreto/60'
                      : 'border-linha bg-white hover:border-asfalto-suave'
                }`}
              >
                {bloqueado ? (
                  <CircleSlash className="mt-0.5 size-5 shrink-0 text-prejuizo" aria-hidden="true" />
                ) : (
                  <CircleCheck
                    className={`mt-0.5 size-5 shrink-0 ${marcado ? 'text-placa' : 'text-linha'}`}
                    aria-hidden="true"
                  />
                )}
                <span className="min-w-0">
                  <span className={`block font-bold ${bloqueado && !marcado ? 'text-asfalto-suave' : ''}`}>{opcao.titulo}</span>
                  {opcao.detalhe && <span className="block text-sm text-asfalto-suave">{opcao.detalhe}</span>}
                  {opcao.bloqueio && <span className="block text-sm font-semibold text-prejuizo">{opcao.bloqueio}</span>}
                </span>
              </button>
            )
          })}
        </div>
      )}
      {erro && <p className="mt-1.5 text-sm text-prejuizo">{erro}</p>}
    </fieldset>
  )
}
