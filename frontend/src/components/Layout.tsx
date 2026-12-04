import { CalendarRange, ChartColumnBig, IdCard, LogOut, Route, Truck, Users } from 'lucide-react'
import { NavLink, Outlet } from 'react-router'
import { useAutenticacao } from '../auth/contexto'
import { Logo } from './Logo'

const NAVEGACAO = [
  { para: '/', nome: 'Agenda', icone: CalendarRange, fim: true },
  { para: '/viagens', nome: 'Viagens', icone: Route, fim: false },
  { para: '/veiculos', nome: 'Veículos', icone: Truck, fim: false },
  { para: '/motoristas', nome: 'Motoristas', icone: IdCard, fim: false },
  { para: '/passageiros', nome: 'Passageiros', icone: Users, fim: false },
  { para: '/relatorios', nome: 'Relatórios', icone: ChartColumnBig, fim: false },
]

/** No celular, relatórios ficam no topo e o resto embaixo, ao alcance do polegar. */
const NAVEGACAO_INFERIOR = NAVEGACAO.filter((item) => item.para !== '/relatorios')

/**
 * Estrutura das telas autenticadas.
 * No computador a navegação fica na lateral e o conteúdo usa a largura que a agenda pede.
 */
export function Layout() {
  const { administrador, sair } = useAutenticacao()

  return (
    <div className="min-h-dvh md:grid md:grid-cols-[14rem_1fr]">
      <a
        href="#conteudo"
        className="sr-only focus:not-sr-only focus:absolute focus:left-3 focus:top-3 focus:z-50 focus:rounded focus:bg-white focus:px-3 focus:py-2"
      >
        Pular para o conteúdo
      </a>

      <header className="sticky top-0 z-20 flex items-center justify-between border-b border-linha bg-concreto/95 px-4 py-2.5 backdrop-blur md:hidden">
        <Logo />
        <div className="flex items-center">
          <NavLink
            to="/relatorios"
            className="flex min-h-11 items-center gap-1.5 rounded-lg px-3 text-sm font-semibold text-asfalto-suave hover:bg-black/5"
          >
            <ChartColumnBig className="size-4" aria-hidden="true" />
            Relatórios
          </NavLink>
          <button
            type="button"
            onClick={sair}
            className="flex min-h-11 items-center gap-1.5 rounded-lg px-3 text-sm font-semibold text-asfalto-suave hover:bg-black/5"
          >
            <LogOut className="size-4" aria-hidden="true" />
            Sair
          </button>
        </div>
      </header>

      <aside className="hidden border-r border-linha bg-white md:sticky md:top-0 md:flex md:h-dvh md:flex-col md:px-3 md:py-6">
        <div className="px-1">
          <Logo />
        </div>
        <nav aria-label="Principal" className="mt-8 flex flex-col gap-1">
          {NAVEGACAO.map(({ para, nome, icone: Icone, fim }) => (
            <NavLink
              key={para}
              to={para}
              end={fim}
              className={({ isActive }) =>
                `flex min-h-11 items-center gap-3 rounded-lg border-l-4 px-3 font-semibold ${
                  isActive ? 'border-faixa bg-concreto text-asfalto' : 'border-transparent text-asfalto-suave hover:bg-concreto'
                }`
              }
            >
              <Icone className="size-5" aria-hidden="true" />
              {nome}
            </NavLink>
          ))}
        </nav>
        <div className="mt-auto border-t border-linha px-1 pt-4">
          <p className="truncate text-sm font-semibold">{administrador?.nome}</p>
          <p className="truncate text-xs text-asfalto-suave">{administrador?.email}</p>
          <button
            type="button"
            onClick={sair}
            className="mt-3 flex min-h-10 items-center gap-2 text-sm font-semibold text-asfalto-suave hover:text-asfalto"
          >
            <LogOut className="size-4" aria-hidden="true" />
            Sair
          </button>
        </div>
      </aside>

      <main id="conteudo" className="mx-auto w-full max-w-6xl min-w-0 px-4 pb-28 pt-5 md:px-8 md:pb-12 md:pt-8">
        <Outlet />
      </main>

      <nav
        aria-label="Principal"
        className="fixed inset-x-0 bottom-0 z-20 grid grid-cols-5 border-t border-linha bg-white pb-[env(safe-area-inset-bottom)] md:hidden"
      >
        {NAVEGACAO_INFERIOR.map(({ para, nome, icone: Icone, fim }) => (
          <NavLink
            key={para}
            to={para}
            end={fim}
            className={({ isActive }) =>
              `relative flex min-h-16 flex-col items-center justify-center gap-1 text-[0.7rem] font-semibold ${
                isActive ? 'text-asfalto' : 'text-asfalto-suave'
              }`
            }
          >
            {({ isActive }) => (
              <>
                {isActive && <span className="absolute inset-x-4 top-0 h-1 rounded-b bg-faixa" aria-hidden="true" />}
                <Icone className="size-6" aria-hidden="true" />
                {nome}
              </>
            )}
          </NavLink>
        ))}
      </nav>
    </div>
  )
}
