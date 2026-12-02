import type { TipoCombustivel } from '../types/api'

/**
 * Último preço do litro usado para cada combustível, guardado no navegador.
 * Serve só para sugerir o valor no formulário; o preço que vale é o que for enviado na corrida.
 */
const chave = (combustivel: TipoCombustivel) => `rotacerta.precoLitro.${combustivel}`

export function lerUltimoPreco(combustivel: TipoCombustivel): number | null {
  try {
    const salvo = Number(localStorage.getItem(chave(combustivel)))
    return Number.isFinite(salvo) && salvo > 0 ? salvo : null
  } catch {
    return null
  }
}

export function guardarUltimoPreco(combustivel: TipoCombustivel, preco: number) {
  try {
    localStorage.setItem(chave(combustivel), String(preco))
  } catch {
    // navegador sem armazenamento: a sugestão só não fica salva
  }
}
