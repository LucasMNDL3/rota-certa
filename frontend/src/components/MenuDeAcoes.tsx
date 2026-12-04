import { Ellipsis } from 'lucide-react'
import { useEffect, useId, useRef, useState, type CSSProperties, type ReactNode } from 'react'
import { Link } from 'react-router'

export type AcaoDoMenu =
  | { tipo: 'link'; texto: string; para: string; icone?: ReactNode }
  | { tipo: 'botao'; texto: string; aoClicar: () => void; icone?: ReactNode; perigo?: boolean }

/** Altura reservada para o menu: abaixo do botão se couber, senão acima. */
const ALTURA_MENU = 40 * 5

/**
 * Menu "⋯" da linha da tabela, para as ações que não cabem como botão: abrir, editar, duplicar, cancelar.
 * Fica em posição fixa na tela, para não ser cortado pela rolagem da tabela, e acompanha o botão se a página rolar.
 * Fecha com Esc, com clique fora e ao escolher uma ação.
 */
export function MenuDeAcoes({ rotulo, acoes }: { rotulo: string; acoes: AcaoDoMenu[] }) {
  const [posicao, setPosicao] = useState<CSSProperties | null>(null)
  const aberto = posicao !== null
  const raiz = useRef<HTMLDivElement>(null)
  const botao = useRef<HTMLButtonElement>(null)
  const idMenu = useId()

  const posicionar = () => {
    if (!botao.current) return
    const caixa = botao.current.getBoundingClientRect()
    const cabeAbaixo = window.innerHeight - caixa.bottom > ALTURA_MENU
    setPosicao({
      position: 'fixed',
      right: window.innerWidth - caixa.right,
      ...(cabeAbaixo ? { top: caixa.bottom + 4 } : { bottom: window.innerHeight - caixa.top + 4 }),
    })
  }

  const alternar = () => (aberto ? setPosicao(null) : posicionar())

  useEffect(() => {
    if (!aberto) return
    const fechar = () => setPosicao(null)
    // Rolou a página ou a tabela com o menu aberto: ele acompanha o botão
    const acompanhar = () => posicionar()
    const fecharFora = (evento: MouseEvent) => {
      if (!raiz.current?.contains(evento.target as Node)) fechar()
    }
    const fecharComEsc = (evento: KeyboardEvent) => {
      if (evento.key === 'Escape') fechar()
    }
    document.addEventListener('mousedown', fecharFora)
    document.addEventListener('keydown', fecharComEsc)
    window.addEventListener('scroll', acompanhar, true)
    window.addEventListener('resize', fechar)
    return () => {
      document.removeEventListener('mousedown', fecharFora)
      document.removeEventListener('keydown', fecharComEsc)
      window.removeEventListener('scroll', acompanhar, true)
      window.removeEventListener('resize', fechar)
    }
  }, [aberto])

  const classeItem = (perigo?: boolean) =>
    `flex w-full items-center gap-2 px-3 py-2 text-left text-sm font-medium hover:bg-fundo ${perigo ? 'text-perigo' : 'text-grafite'}`

  return (
    <div ref={raiz} className="relative">
      <button
        ref={botao}
        type="button"
        aria-label={rotulo}
        aria-haspopup="menu"
        aria-expanded={aberto}
        aria-controls={aberto ? idMenu : undefined}
        onClick={alternar}
        className="flex size-8 items-center justify-center rounded-md text-grafite-suave hover:bg-fundo hover:text-grafite"
      >
        <Ellipsis className="size-4" aria-hidden="true" />
      </button>
      {aberto && (
        <div
          id={idMenu}
          role="menu"
          style={posicao}
          className="z-30 min-w-44 overflow-hidden rounded-lg border border-linha bg-white py-1 shadow-[0_6px_20px_rgb(16_17_20/0.12)]"
        >
          {acoes.map((acao) =>
            acao.tipo === 'link' ? (
              <Link key={acao.texto} role="menuitem" to={acao.para} className={classeItem()} onClick={() => setPosicao(null)}>
                {acao.icone}
                {acao.texto}
              </Link>
            ) : (
              <button
                key={acao.texto}
                type="button"
                role="menuitem"
                className={classeItem(acao.perigo)}
                onClick={() => {
                  setPosicao(null)
                  acao.aoClicar()
                }}
              >
                {acao.icone}
                {acao.texto}
              </button>
            ),
          )}
        </div>
      )}
    </div>
  )
}
