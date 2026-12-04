import { describe, expect, it } from 'vitest'
import { DIA_MS, colunaClicada, distribuirNaSemana, intervaloDoAfastamento, posicaoNaSemana, posicaoNoIntervalo } from './posicao'
import { inicioDoDia } from '../../lib/datas'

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

describe('blocos da semana em dias inteiros', () => {
  const segundaMs = inicioDoDia(SEGUNDA)
  const item = (id: string, inicio: string, fim: string) => ({ id, inicioMs: ms(inicio), fimMs: ms(fim) })

  it('o mesmo carro de manhã e à tarde fica em duas faixas no mesmo dia', () => {
    const { blocos, faixas } = distribuirNaSemana(
      [item('tarde', '2026-12-11T12:00:00-03:00', '2026-12-11T16:00:00-03:00'), item('manha', '2026-12-11T08:00:00-03:00', '2026-12-11T12:00:00-03:00')],
      segundaMs,
    )

    expect(faixas).toBe(2)
    expect(blocos.find((b) => b.id === 'manha')).toMatchObject({ primeiroDia: 4, ultimoDia: 4, faixa: 0 })
    expect(blocos.find((b) => b.id === 'tarde')).toMatchObject({ primeiroDia: 4, ultimoDia: 4, faixa: 1 })
  })

  it('viagem de dois dias ocupa os dois, e a do dia seguinte volta para a primeira faixa', () => {
    const { blocos, faixas } = distribuirNaSemana(
      [item('longa', '2026-12-08T05:00:00-03:00', '2026-12-09T20:00:00-03:00'), item('depois', '2026-12-10T07:00:00-03:00', '2026-12-10T12:00:00-03:00')],
      segundaMs,
    )

    expect(faixas).toBe(1)
    expect(blocos[0]).toMatchObject({ id: 'longa', primeiroDia: 1, ultimoDia: 2, faixa: 0 })
    expect(blocos[1]).toMatchObject({ id: 'depois', primeiroDia: 3, faixa: 0 })
  })

  it('corta nas bordas da semana e avisa que continua', () => {
    const { blocos } = distribuirNaSemana([item('ferias', '2026-12-02T00:00:00-03:00', '2026-12-16T00:00:00-03:00')], segundaMs)

    expect(blocos[0]).toMatchObject({ primeiroDia: 0, ultimoDia: 6, continuaAntes: true, continuaDepois: true })
  })

  it('voltar à meia-noite não ocupa o dia seguinte, e o que está fora da semana some', () => {
    const { blocos } = distribuirNaSemana(
      [item('ate-meia-noite', '2026-12-07T18:00:00-03:00', '2026-12-08T00:00:00-03:00'), item('fora', '2026-12-14T08:00:00-03:00', '2026-12-14T10:00:00-03:00')],
      segundaMs,
    )

    expect(blocos).toHaveLength(1)
    expect(blocos[0]).toMatchObject({ primeiroDia: 0, ultimoDia: 0 })
  })

  it('linha sem nada ainda tem uma faixa', () => {
    expect(distribuirNaSemana([], segundaMs)).toEqual({ blocos: [], faixas: 1 })
  })
})
