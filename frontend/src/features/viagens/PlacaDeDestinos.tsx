import { nomeCurto } from '../../lib/formatar'
import type { Local } from '../../types/api'

/**
 * O percurso desenhado como uma placa verde de rodovia: um destino por linha, na ordem da visita,
 * com a seta de cada trecho. É a mesma linguagem do logo e da agenda.
 */
export function PlacaDeDestinos({ origem, destinos, retornaAOrigem }: { origem: Local; destinos: Local[]; retornaAOrigem: boolean }) {
  const paradas = [...destinos.map((destino) => nomeCurto(destino.endereco)), ...(retornaAOrigem ? [nomeCurto(origem.endereco)] : [])]
  return (
    <div className="inline-flex max-w-full rounded-xl bg-placa p-1.5" role="img" aria-label={`Saída de ${nomeCurto(origem.endereco)}, depois ${paradas.join(', ')}`}>
      <div className="min-w-0 rounded-lg border-2 border-white px-4 py-3 text-white" aria-hidden="true">
        <p className="text-sm font-semibold text-white/80">Saída: {nomeCurto(origem.endereco)}</p>
        <ol className="mt-1 grid gap-0.5">
          {paradas.map((parada, indice) => (
            <li key={`${parada}-${indice}`} className="flex items-baseline gap-2 text-2xl font-extrabold leading-tight tracking-tight sm:text-3xl">
              <span className="text-lg sm:text-xl">{retornaAOrigem && indice === paradas.length - 1 ? '↩' : '↑'}</span>
              <span className="truncate">{parada}</span>
            </li>
          ))}
        </ol>
      </div>
    </div>
  )
}
