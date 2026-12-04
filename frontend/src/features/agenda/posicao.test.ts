import { describe, expect, it } from 'vitest'
import { DIA_MS, colunaClicada, intervaloDoAfastamento, posicaoNaSemana, posicaoNoIntervalo } from './posicao'

const ms = (iso: string) => new Date(iso).getTime()
// Semana de segunda 07/12/2026 a domingo 13/12/2026 (Brasília)
const SEGUNDA = '2026-12-07'

describe('posição na linha do tempo da semana', () => {
  it('posiciona uma viagem de quarta das 07:00 às 19:00', () => {
    const posicao = posicaoNaSemana(ms('2026-12-09T07:00:00-03:00'), ms('2026-12-09T19:00:00-03:00'), SEGUNDA)!

    // quarta = 2 dias e 7 h depois do início: (2 × 24 + 7) / 168
    expect(posicao.esquerda).toBeCloseTo((55 / 168) * 100)
    expect(posicao.largura).toBeCloseTo((12 / 168) * 100)
    expect(posicao.continuaAntes).toBe(false)
    expect(posicao.continuaDepois).toBe(false)
  })

  it('corta o que passa das bordas da semana', () => {
    const posicao = posicaoNaSemana(ms('2026-12-05T08:00:00-03:00'), ms('2026-12-08T00:00:00-03:00'), SEGUNDA)!

    expect(posicao.esquerda).toBe(0)
    expect(posicao.largura).toBeCloseTo((24 / 168) * 100)
    expect(posicao.continuaAntes).toBe(true)
  })

  it('ignora o que não toca a semana, inclusive o que termina exatamente na segunda 00:00', () => {
    expect(posicaoNaSemana(ms('2026-12-06T08:00:00-03:00'), ms('2026-12-07T00:00:00-03:00'), SEGUNDA)).toBeNull()
    expect(posicaoNaSemana(ms('2026-12-14T00:00:00-03:00'), ms('2026-12-14T08:00:00-03:00'), SEGUNDA)).toBeNull()
  })

  it('afastamento ocupa os dias inteiros, do primeiro ao último', () => {
    const { inicioMs, fimMs } = intervaloDoAfastamento('2026-12-10', '2026-12-11')
    const posicao = posicaoNaSemana(inicioMs, fimMs, SEGUNDA)!

    expect(posicao.esquerda).toBeCloseTo((3 / 7) * 100)
    expect(posicao.largura).toBeCloseTo((2 / 7) * 100)
  })

  it('na visão de um dia, posiciona pelas horas', () => {
    const posicao = posicaoNoIntervalo(ms('2026-12-09T06:00:00-03:00'), ms('2026-12-09T18:00:00-03:00'),
      ms('2026-12-09T00:00:00-03:00'), DIA_MS)!

    expect(posicao.esquerda).toBeCloseTo(25)
    expect(posicao.largura).toBeCloseTo(50)
  })

  it('descobre a coluna clicada pela posição', () => {
    expect(colunaClicada(0, 700, 7)).toBe(0)
    expect(colunaClicada(250, 700, 7)).toBe(2)
    expect(colunaClicada(700, 700, 7)).toBe(6)
    expect(colunaClicada(479, 960, 24)).toBe(11)
  })
})
