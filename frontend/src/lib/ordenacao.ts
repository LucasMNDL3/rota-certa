/** Ordenação das tabelas: coluna e direção, como num filtro de planilha. */

export type Direcao = 'asc' | 'desc'

export interface Ordem<C extends string> {
  coluna: C
  direcao: Direcao
}

/** Clicar na coluna já ordenada inverte a direção; numa nova, começa pela direção padrão dela. */
export function proximaOrdem<C extends string>(atual: Ordem<C>, coluna: C, padrao: Direcao = 'asc'): Ordem<C> {
  if (atual.coluna === coluna) return { coluna, direcao: atual.direcao === 'asc' ? 'desc' : 'asc' }
  return { coluna, direcao: padrao }
}

/** Compara textos em português e números dentro do texto: "V-2" antes de "V-10", "75" depois de "9". */
export const compararTexto = new Intl.Collator('pt-BR', { numeric: true, sensitivity: 'base' }).compare

/** Ordena uma cópia da lista; vazios (nulo ou "") ficam sempre no fim, em qualquer direção. */
export function ordenar<T>(itens: T[], chave: (item: T) => string | number | null, direcao: Direcao): T[] {
  const sinal = direcao === 'asc' ? 1 : -1
  return [...itens].sort((a, b) => {
    const va = chave(a)
    const vb = chave(b)
    const vazioA = va === null || va === ''
    const vazioB = vb === null || vb === ''
    if (vazioA || vazioB) return vazioA === vazioB ? 0 : vazioA ? 1 : -1
    const comparacao = typeof va === 'number' && typeof vb === 'number' ? va - vb : compararTexto(String(va), String(vb))
    return comparacao * sinal
  })
}
