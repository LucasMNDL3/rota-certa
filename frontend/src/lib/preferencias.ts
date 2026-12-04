/**
 * Pequenas lembranças do navegador para agilizar o formulário de viagem.
 * Só sugerem valores: o que vale é o que for salvo na viagem.
 */
const CHAVE_ORIGEM = 'rotacerta.origemPadrao'

export function lerOrigemPadrao(): string {
  try {
    return localStorage.getItem(CHAVE_ORIGEM) ?? ''
  } catch {
    return ''
  }
}

export function guardarOrigemPadrao(origem: string) {
  try {
    localStorage.setItem(CHAVE_ORIGEM, origem)
  } catch {
    // navegador sem armazenamento: a sugestão só não fica salva
  }
}
