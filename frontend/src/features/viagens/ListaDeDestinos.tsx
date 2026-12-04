import { ArrowDown, ArrowUp, Plus, X } from 'lucide-react'
import { Botao } from '../../components/ui'
import { CampoEndereco } from './CampoEndereco'

const MAXIMO_DESTINOS = 10

interface Props {
  destinos: string[]
  aoMudar: (destinos: string[]) => void
  erros?: (string | undefined)[]
}

/** Cidades ou locais da viagem, na ordem da visita. A ordem muda a rota e os km. */
export function ListaDeDestinos({ destinos, aoMudar, erros = [] }: Props) {
  const trocar = (indice: number, valor: string) => aoMudar(destinos.map((d, i) => (i === indice ? valor : d)))
  const mover = (indice: number, direcao: -1 | 1) => {
    const novos = [...destinos]
    ;[novos[indice], novos[indice + direcao]] = [novos[indice + direcao], novos[indice]]
    aoMudar(novos)
  }

  return (
    <fieldset>
      <legend className="mb-1.5 text-sm font-semibold">Destinos, na ordem da visita</legend>
      <ol className="grid gap-3">
        {destinos.map((destino, indice) => (
          <li key={indice} className="flex items-start gap-2">
            <span
              className="mt-[2.15rem] flex size-7 shrink-0 items-center justify-center rounded-full bg-placa text-sm font-bold text-white"
              aria-hidden="true"
            >
              {indice + 1}
            </span>
            <div className="min-w-0 flex-1">
              <CampoEndereco
                rotulo={`Destino ${indice + 1}`}
                valor={destino}
                aoMudar={(valor) => trocar(indice, valor)}
                placeholder="Cidade ou local, como Anápolis, GO"
                erro={erros[indice]}
              />
            </div>
            <div className="mt-7 flex shrink-0">
              {destinos.length > 1 && (
                <>
                  <button
                    type="button"
                    aria-label={`Subir destino ${indice + 1}`}
                    disabled={indice === 0}
                    onClick={() => mover(indice, -1)}
                    className="flex size-11 items-center justify-center rounded-lg text-asfalto-suave hover:bg-black/5 disabled:opacity-30"
                  >
                    <ArrowUp className="size-5" aria-hidden="true" />
                  </button>
                  <button
                    type="button"
                    aria-label={`Descer destino ${indice + 1}`}
                    disabled={indice === destinos.length - 1}
                    onClick={() => mover(indice, 1)}
                    className="flex size-11 items-center justify-center rounded-lg text-asfalto-suave hover:bg-black/5 disabled:opacity-30"
                  >
                    <ArrowDown className="size-5" aria-hidden="true" />
                  </button>
                  <button
                    type="button"
                    aria-label={`Remover destino ${indice + 1}`}
                    onClick={() => aoMudar(destinos.filter((_, i) => i !== indice))}
                    className="flex size-11 items-center justify-center rounded-lg text-asfalto-suave hover:bg-prejuizo-claro hover:text-prejuizo"
                  >
                    <X className="size-5" aria-hidden="true" />
                  </button>
                </>
              )}
            </div>
          </li>
        ))}
      </ol>
      {destinos.length < MAXIMO_DESTINOS && (
        <Botao
          variante="discreto"
          className="mt-2"
          icone={<Plus className="size-4" aria-hidden="true" />}
          onClick={() => aoMudar([...destinos, ''])}
        >
          Adicionar destino
        </Botao>
      )}
    </fieldset>
  )
}
