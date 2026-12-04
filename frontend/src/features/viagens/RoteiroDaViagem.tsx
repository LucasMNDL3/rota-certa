import { nomeCurto } from '../../lib/formatar'
import type { Local } from '../../types/api'

/**
 * O roteiro da viagem num painel grafite: a saída e cada parada na ordem da visita,
 * ligadas por uma linha laranja, como o traçado de uma rota.
 */
export function RoteiroDaViagem({ origem, destinos, retornaAOrigem }: { origem: Local; destinos: Local[]; retornaAOrigem: boolean }) {
  const paradas = [
    ...destinos.map((destino) => ({ nome: nomeCurto(destino.endereco), volta: false })),
    ...(retornaAOrigem ? [{ nome: nomeCurto(origem.endereco), volta: true }] : []),
  ]
  return (
    <div
      className="max-w-full rounded-xl bg-grafite px-5 py-4 text-white"
      role="img"
      aria-label={`Saída de ${nomeCurto(origem.endereco)}, depois ${paradas.map((parada) => parada.nome).join(', ')}`}
    >
      <ol className="relative grid gap-2.5" aria-hidden="true">
        <span className="absolute bottom-3 left-[0.4rem] top-3 w-0.5 bg-marca/70" />
        <li className="relative flex items-center gap-3">
          <span className="size-3.5 shrink-0 rounded-full border-[3px] border-marca bg-grafite" />
          <span className="truncate text-sm text-white/70">Saída: {nomeCurto(origem.endereco)}</span>
        </li>
        {paradas.map((parada, indice) => (
          <li key={`${parada.nome}-${indice}`} className="relative flex items-center gap-3">
            <span className={`size-3.5 shrink-0 rounded-full ${parada.volta ? 'border-[3px] border-marca bg-grafite' : 'bg-marca'}`} />
            <span className="truncate text-xl font-bold leading-tight tracking-tight [font-stretch:112.5%] sm:text-2xl">
              {parada.volta ? `Volta a ${parada.nome}` : parada.nome}
            </span>
          </li>
        ))}
      </ol>
    </div>
  )
}
