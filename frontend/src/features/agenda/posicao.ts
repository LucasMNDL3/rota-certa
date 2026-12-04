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
 * Posição de um intervalo [início, fim) dentro da janela [começo, começo + duração).
 * Devolve nulo se o intervalo não tem nenhum instante na janela.
 */
export function posicaoNoIntervalo(inicioMs: number, fimMs: number, comecoMs: number, duracaoMs: number): Posicao | null {
  const finalMs = comecoMs + duracaoMs
  if (fimMs <= comecoMs || inicioMs >= finalMs) return null
  const esquerdaMs = Math.max(inicioMs, comecoMs)
  const direitaMs = Math.min(fimMs, finalMs)
  return {
    esquerda: ((esquerdaMs - comecoMs) / duracaoMs) * 100,
    largura: ((direitaMs - esquerdaMs) / duracaoMs) * 100,
    continuaAntes: inicioMs < comecoMs,
    continuaDepois: fimMs > finalMs,
  }
}

/** Posição na semana que começa na segunda-feira informada. */
export const posicaoNaSemana = (inicioMs: number, fimMs: number, segunda: string) =>
  posicaoNoIntervalo(inicioMs, fimMs, inicioDoDia(segunda), SEMANA_MS)

/** Afastamento em dias inteiros: da meia-noite do primeiro dia à meia-noite depois do último. */
export const intervaloDoAfastamento = (inicio: string, fim: string) => ({
  inicioMs: inicioDoDia(inicio),
  fimMs: inicioDoDia(somarDias(fim, 1)),
})

/** Coluna clicada numa faixa com {@code colunas} colunas iguais, pela posição horizontal. */
export const colunaClicada = (deslocamentoX: number, largura: number, colunas: number) =>
  Math.min(colunas - 1, Math.max(0, Math.floor((deslocamentoX / largura) * colunas)))

export interface ItemDaSemana {
  id: string
  inicioMs: number
  fimMs: number
}

export interface BlocoDaSemana {
  id: string
  /** Primeiro e último dia ocupados, de 0 (segunda) a 6 (domingo) */
  primeiroDia: number
  ultimoDia: number
  /** Faixa da linha em que o bloco fica (0 é a de cima) */
  faixa: number
  continuaAntes: boolean
  continuaDepois: boolean
}

/**
 * Na semana, cada item ocupa os dias inteiros que toca, para caber hora e destino escritos.
 * Itens que dividem um dia (ex.: o mesmo carro de manhã e à tarde) vão para faixas diferentes,
 * uma embaixo da outra. O retorno é exclusivo: voltar à meia-noite não ocupa o dia seguinte.
 */
export function distribuirNaSemana(itens: ItemDaSemana[], segundaMs: number): { blocos: BlocoDaSemana[]; faixas: number } {
  const fimDaSemanaMs = segundaMs + SEMANA_MS
  const dia = (instanteMs: number) => Math.floor((instanteMs - segundaMs) / DIA_MS)

  const visiveis = itens
    .filter((item) => item.fimMs > segundaMs && item.inicioMs < fimDaSemanaMs)
    .map((item) => ({
      id: item.id,
      inicioMs: item.inicioMs,
      primeiroDia: Math.max(0, dia(item.inicioMs)),
      ultimoDia: Math.min(6, dia(item.fimMs - 1)),
      continuaAntes: item.inicioMs < segundaMs,
      continuaDepois: item.fimMs > fimDaSemanaMs,
    }))
    .sort((a, b) => a.primeiroDia - b.primeiroDia || a.inicioMs - b.inicioMs)

  const ultimoDiaDaFaixa: number[] = []
  const blocos = visiveis.map((item): BlocoDaSemana => {
    let faixa = ultimoDiaDaFaixa.findIndex((ultimo) => ultimo < item.primeiroDia)
    if (faixa === -1) faixa = ultimoDiaDaFaixa.length
    ultimoDiaDaFaixa[faixa] = item.ultimoDia
    const { id, primeiroDia, ultimoDia, continuaAntes, continuaDepois } = item
    return { id, primeiroDia, ultimoDia, faixa, continuaAntes, continuaDepois }
  })
  return { blocos, faixas: Math.max(1, ultimoDiaDaFaixa.length) }
}
