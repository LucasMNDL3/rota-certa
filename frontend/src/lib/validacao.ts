import { z } from 'zod'
import { lerDecimal } from './formatar'

interface OpcoesDecimal {
  obrigatorio?: boolean
  maximo: number
  permiteZero?: boolean
}

/**
 * Campo numérico digitado no padrão brasileiro ("6,29").
 * O valor continua texto no formulário e vira número só no envio, com {@link lerDecimal}.
 * As regras espelham as do backend (docs/requisitos.md, RN14).
 */
export function decimal({ obrigatorio = true, maximo, permiteZero = false }: OpcoesDecimal) {
  return z.string().superRefine((texto, contexto) => {
    if (texto.trim() === '') {
      if (obrigatorio) contexto.addIssue({ code: z.ZodIssueCode.custom, message: 'Preencha este campo.' })
      return
    }
    const numero = lerDecimal(texto)
    if (Number.isNaN(numero)) {
      contexto.addIssue({ code: z.ZodIssueCode.custom, message: 'Use só números, como 6,29.' })
    } else if (permiteZero ? numero < 0 : numero <= 0) {
      contexto.addIssue({
        code: z.ZodIssueCode.custom,
        message: permiteZero ? 'Não pode ser negativo.' : 'Deve ser maior que zero.',
      })
    } else if (numero > maximo) {
      contexto.addIssue({
        code: z.ZodIssueCode.custom,
        message: `Use um valor de até ${maximo.toLocaleString('pt-BR')}.`,
      })
    }
  })
}

/** Texto opcional: vazio vira null no envio. */
export const textoOuNulo = (texto: string | undefined) => (texto && texto.trim() !== '' ? texto.trim() : null)

/** Número opcional: vazio vira null no envio. */
export const decimalOuNulo = (texto: string | undefined) => {
  const numero = lerDecimal(texto)
  return Number.isNaN(numero) ? null : numero
}
