import { inicioDoDia, somarDias } from '../../lib/datas'

export const DIA_MS = 24 * 60 * 60 * 1000
export const SEMANA_MS = 7 * DIA_MS

export interface Posicao {
  /** Início da barra, em % da semana */
  esquerda: number
  /** Largura da barra, em % da semana */
  largura: number
  /** Começou antes da segunda-feira */
  continuaAntes: boolean
  /** Termina depois do domingo */
  continuaDepois: boolean
}

/**
 * Posição de um intervalo [início, fim) na semana que começa na segunda-feira informada.
 * Devolve nulo se o intervalo não tem nenhum instante na semana.
 */
export function posicaoNaSemana(inicioMs: number, fimMs: number, segunda: string): Posicao | null {
  const comeco = inicioDoDia(segunda)
  const final = comeco + SEMANA_MS
  if (fimMs <= comeco || inicioMs >= final) return null
  const esquerdaMs = Math.max(inicioMs, comeco)
  const direitaMs = Math.min(fimMs, final)
  return {
    esquerda: ((esquerdaMs - comeco) / SEMANA_MS) * 100,
    largura: ((direitaMs - esquerdaMs) / SEMANA_MS) * 100,
    continuaAntes: inicioMs < comeco,
    continuaDepois: fimMs > final,
  }
}

/** Afastamento em dias inteiros: da meia-noite do primeiro dia à meia-noite depois do último. */
export const intervaloDoAfastamento = (inicio: string, fim: string) => ({
  inicioMs: inicioDoDia(inicio),
  fimMs: inicioDoDia(somarDias(fim, 1)),
})

/** Dia da semana (0 = segunda) clicado numa faixa, pela posição horizontal. */
export const diaClicado = (deslocamentoX: number, largura: number) =>
  Math.min(6, Math.max(0, Math.floor((deslocamentoX / largura) * 7)))
