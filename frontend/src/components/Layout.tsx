import { CalendarRange, ChartColumnBig, FileText, IdCard, ListChecks, LogOut, Truck, Users } from 'lucide-react'
import { NavLink, Outlet } from 'react-router'
import { useAutenticacao } from '../auth/contexto'
import { Logo } from './Logo'

const NAVEGACAO = [
  { para: '/', nome: 'Agenda', curto: 'Agenda', icone: CalendarRange, fim: true, grupo: 'Operação' },
  { para: '/viagens', nome: 'Portarias', curto: 'Portarias', icone: FileText, fim: false, grupo: 'Operação' },
  { para: '/disponibilidade', nome: 'Disponibilidade', curto: 'Disponível', icone: ListChecks, fim: false, grupo: 'Operação' },
  { para: '/veiculos', nome: 'Veículos', curto: 'Veículos', icone: Truck, fim: false, grupo: 'Cadastros' },
  { para: '/motoristas', nome: 'Motoristas', curto: 'Motoristas', icone: IdCard, fim: false, grupo: 'Cadastros' },
  { para: '/passageiros', nome: 'Passageiros', curto: 'Passageiros', icone: Users, fim: false, grupo: 'Cadastros' },
  { para: '/relatorios', nome: 'Relatórios', curto: 'Relatórios', icone: ChartColumnBig, fim: false, grupo: 'Custos' },
]

const GRUPOS = [...new Set(NAVEGACAO.map((item) => item.grupo))]

/** No celular, passageiros e relatórios ficam no topo e a operação embaixo, ao alcance do polegar. */
const NO_TOPO = ['/passageiros', '/relatorios']
const NAVEGACAO_INFERIOR = NAVEGACAO.filter((item) => !NO_TOPO.includes(item.para))

/**
 * Estrutura das telas autenticadas.
 * No computador a navegação fica na lateral e o conteúdo usa a largura que a agenda pede.
 */
export function Layout() {
  const { administrador, sair } = useAutenticacao()

  return (
    <div className="min-h-dvh md:grid md:grid-cols-[14rem_1fr] md:bg-[linear-gradient(to_right,var(--color-grafite-profundo)_14rem,transparent_14rem)]">
      <a
        href="#conteudo"
        className="sr-only focus:not-sr-only focus:absolute focus:left-3 focus:top-3 focus:z-50 focus:rounded focus:bg-white focus:px-3 focus:py-2"
      >
        Pular para o conteúdo
      </a>

      <header className="sticky top-0 z-20 flex items-center justify-between border-b border-linha bg-white/95 px-4 py-2.5 backdrop-blur md:hidden">
        <Logo />
        <div className="flex items-center">
          {NAVEGACAO.filter((item) => NO_TOPO.includes(item.para)).map(({ para, nome, icone: Icone }) => (
            <NavLink
              key={para}
              to={para}
              aria-label={nome}
              title={nome}
              className={({ isActive }) =>
                `flex size-11 items-center justify-center rounded-lg hover:bg-black/5 ${isActive ? 'text-marca-texto' : 'text-grafite-suave'}`
              }
            >
              <Icone className="size-5" aria-hidden="true" />
            </NavLink>
          ))}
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

      <aside className="hidden bg-grafite-profundo text-white md:sticky md:top-0 md:flex md:h-dvh md:flex-col md:px-3 md:py-5">
        <div className="px-2">
          <Logo tema="escuro" />
        </div>
        <nav aria-label="Principal" className="mt-8 flex flex-col gap-5">
          {GRUPOS.map((grupo) => (
            <div key={grupo}>
              <p className="mb-1 px-3 text-xs font-semibold text-white/40">{grupo}</p>
              <ul className="flex flex-col gap-px">
                {NAVEGACAO.filter((item) => item.grupo === grupo).map(({ para, nome, icone: Icone, fim }) => (
                  <li key={para}>
                    <NavLink
                      to={para}
                      end={fim}
                      className={({ isActive }) =>
                        `relative flex min-h-9 items-center gap-2.5 rounded-md px-3 text-[0.9375rem] font-medium transition-colors ${
                          isActive ? 'bg-white/[0.08] text-white' : 'text-white/65 hover:bg-white/[0.05] hover:text-white'
                        }`
                      }
                    >
                      {({ isActive }) => (
                        <>
                          {isActive && <span className="absolute inset-y-1.5 -left-3 w-[3px] bg-marca" aria-hidden="true" />}
                          <Icone className={`size-[1.125rem] ${isActive ? 'text-marca' : ''}`} aria-hidden="true" />
                          {nome}
                        </>
                      )}
                    </NavLink>
                  </li>
                ))}
              </ul>
            </div>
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

      <main id="conteudo" className="mx-auto w-full max-w-[100rem] min-w-0 px-4 pb-28 pt-5 md:px-8 md:pb-12 md:pt-7">
        <Outlet />
      </main>

      <nav
        aria-label="Principal"
        className="fixed inset-x-0 bottom-0 z-20 grid grid-cols-5 border-t border-linha bg-white pb-[env(safe-area-inset-bottom)] md:hidden"
      >
        {NAVEGACAO_INFERIOR.map(({ para, curto, icone: Icone, fim }) => (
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
                {isActive && <span className="absolute inset-x-4 top-0 h-[3px] bg-marca" aria-hidden="true" />}
                <Icone className="size-6" aria-hidden="true" />
                {curto}
              </>
            )}
          </NavLink>
        ))}
      </nav>
    </div>
  )
}
