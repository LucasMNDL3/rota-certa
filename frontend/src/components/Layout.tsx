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
    <div className="min-h-dvh md:grid md:grid-cols-[15rem_1fr] md:bg-[linear-gradient(to_right,var(--color-grafite-profundo)_15rem,transparent_15rem)]">
      <a
        href="#conteudo"
        className="sr-only focus:not-sr-only focus:absolute focus:left-3 focus:top-3 focus:z-50 focus:rounded focus:bg-white focus:px-3 focus:py-2"
      >
        Pular para o conteúdo
      </a>

      <header className="sticky top-0 z-20 flex items-center justify-between border-b border-linha bg-white/95 px-4 py-2.5 backdrop-blur md:hidden">
        <Logo />
        <div className="flex items-center">
          <NavLink
            to="/relatorios"
            className="flex min-h-11 items-center gap-1.5 rounded-lg px-3 text-sm font-semibold text-grafite-suave hover:bg-black/5"
          >
            <ChartColumnBig className="size-4" aria-hidden="true" />
            Relatórios
          </NavLink>
          <button
            type="button"
            onClick={sair}
            className="flex min-h-11 items-center gap-1.5 rounded-lg px-3 text-sm font-semibold text-grafite-suave hover:bg-black/5"
          >
            <LogOut className="size-4" aria-hidden="true" />
            Sair
          </button>
        </div>
      </header>

      <aside className="hidden bg-grafite-profundo text-white md:sticky md:top-0 md:flex md:h-dvh md:flex-col md:px-3 md:py-6">
        <div className="px-2">
          <Logo tema="escuro" />
        </div>
        <nav aria-label="Principal" className="mt-10 flex flex-col gap-0.5">
          {NAVEGACAO.map(({ para, nome, icone: Icone, fim }) => (
            <NavLink
              key={para}
              to={para}
              end={fim}
              className={({ isActive }) =>
                `relative flex min-h-11 items-center gap-3 rounded-lg px-3 font-medium transition-colors ${
                  isActive ? 'bg-white/[0.08] text-white' : 'text-white/60 hover:bg-white/[0.05] hover:text-white'
                }`
              }
            >
              {({ isActive }) => (
                <>
                  {isActive && <span className="absolute inset-y-2 -left-3 w-1 rounded-r bg-marca" aria-hidden="true" />}
                  <Icone className={`size-5 ${isActive ? 'text-marca' : ''}`} aria-hidden="true" />
                  {nome}
                </>
              )}
            </NavLink>
          ))}
        </nav>
        <div className="mt-auto border-t border-white/10 px-2 pt-4">
          <p className="truncate text-sm font-semibold">{administrador?.nome}</p>
          <p className="truncate text-xs text-white/55">{administrador?.email}</p>
          <button
            type="button"
            onClick={sair}
            className="mt-3 flex min-h-10 items-center gap-2 rounded-lg text-sm font-semibold text-white/60 hover:text-white"
          >
            <LogOut className="size-4" aria-hidden="true" />
            Sair
          </button>
        </div>
      </aside>

      <main id="conteudo" className="mx-auto w-full max-w-7xl min-w-0 px-4 pb-28 pt-5 md:px-10 md:pb-14 md:pt-9">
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
                isActive ? 'text-grafite' : 'text-grafite-suave'
              }`
            }
          >
            {({ isActive }) => (
              <>
                {isActive && <span className="absolute inset-x-4 top-0 h-1 rounded-b bg-marca" aria-hidden="true" />}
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
