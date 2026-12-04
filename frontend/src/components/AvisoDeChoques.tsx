import { CalendarX2 } from 'lucide-react'
import { Link } from 'react-router'
import { ErroApi, mensagemDeErro } from '../api/cliente'
import { Aviso } from './ui'

/**
 * Mostra o erro de uma gravação. Quando a agenda recusou por choque de horário (409),
 * lista todos os choques, cada um com link para a viagem que ocupa o horário.
 */
export function AvisoDeErro({ erro }: { erro: unknown }) {
  if (erro instanceof ErroApi && erro.choques.length > 0) {
    return (
      <div role="alert" className="rounded-lg border border-prejuizo/40 bg-prejuizo-claro px-4 py-3 text-sm text-prejuizo">
        <p className="flex items-center gap-2 font-bold">
          <CalendarX2 className="size-4 shrink-0" aria-hidden="true" />
          {erro.choques.length === 1 ? 'Choque de horário' : `${erro.choques.length} choques de horário`}
        </p>
        <ul className="mt-2 grid gap-1.5">
          {erro.choques.map((choque, indice) => (
            <li key={`${choque.recursoId}-${choque.viagemId ?? 'afastamento'}-${indice}`} className="text-asfalto">
              {choque.mensagem}{' '}
              {choque.viagemId && (
                <Link to={`/viagens/${choque.viagemId}`} className="font-semibold text-prejuizo underline underline-offset-2">
                  Ver viagem
                </Link>
              )}
            </li>
          ))}
        </ul>
      </div>
    )
  }
  return <Aviso>{mensagemDeErro(erro)}</Aviso>
}
