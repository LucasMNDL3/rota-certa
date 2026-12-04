import { ArrowDown, ArrowUp } from 'lucide-react'
import type { ReactNode } from 'react'
import type { Ordem } from '../lib/ordenacao'

/*
 * Tabela densa no estilo de planilha: cabeçalho fixo, linhas de 40 px, números em cifras tabulares.
 * As células que se editam na linha usam a CelulaSelecao; o resto da edição fica no formulário.
 */

export function Tabela({ rotulo, children, className = '' }: { rotulo: string; children: ReactNode; className?: string }) {
  return (
    <div className={`overflow-x-auto rounded-lg border border-linha bg-white ${className}`}>
      <table aria-label={rotulo} className="w-full border-collapse text-sm tabular-nums">
        {children}
      </table>
    </div>
  )
}

/** Classes do cabeçalho de coluna */
export const TH =
  'sticky top-0 z-[1] h-9 border-b border-linha bg-cabecalho px-3 text-left text-[0.8125rem] font-semibold whitespace-nowrap text-grafite-suave'

/** Classes da célula. Use `TD_COMPACTA` em células com controle (seleção, botões), que já têm o próprio respiro. */
export const TD = 'h-10 border-b border-linha px-3 align-middle'
export const TD_COMPACTA = 'h-10 border-b border-linha px-1.5 align-middle'

/** Linha com destaque ao passar o mouse; a apagada é para canceladas e desativados. */
export const LINHA = 'last:[&>td]:border-b-0 hover:bg-cabecalho'
export const LINHA_APAGADA = `${LINHA} text-grafite-suave`

export function ColunaOrdenavel<C extends string>({
  coluna,
  ordem,
  aoOrdenar,
  children,
  className = '',
}: {
  coluna: C
  ordem: Ordem<C>
  aoOrdenar: (coluna: C) => void
  children: ReactNode
  className?: string
}) {
  const ativa = ordem.coluna === coluna
  const Seta = ordem.direcao === 'asc' ? ArrowUp : ArrowDown
  return (
    <th
      scope="col"
      aria-sort={ativa ? (ordem.direcao === 'asc' ? 'ascending' : 'descending') : 'none'}
      className={`${TH} p-0 ${className}`}
    >
      <button
        type="button"
        onClick={() => aoOrdenar(coluna)}
        className={`flex h-9 w-full items-center gap-1 px-3 text-left hover:text-grafite ${ativa ? 'text-grafite' : ''}`}
      >
        {children}
        <Seta className={`size-3.5 shrink-0 ${ativa ? '' : 'opacity-0'}`} aria-hidden="true" />
      </button>
    </th>
  )
}
