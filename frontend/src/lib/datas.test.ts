import { describe, expect, it } from 'vitest'
import { dataEHora, diasDaSemana, hojeIso, inicioDaSemana, intervaloDoPeriodo, paraInstante, somarDias } from './datas'

describe('datas', () => {
  it('usa o fuso de Brasília para saber que dia é hoje', () => {
    // 01:30 UTC do dia 2 ainda é 22:30 do dia 1 em Brasília
    expect(hojeIso(new Date('2026-12-02T01:30:00Z'))).toBe('2026-12-01')
    expect(hojeIso(new Date('2026-12-02T15:00:00Z'))).toBe('2026-12-02')
  })

  it('soma dias atravessando meses e anos', () => {
    expect(somarDias('2026-12-31', 1)).toBe('2027-01-01')
    expect(somarDias('2026-03-01', -1)).toBe('2026-02-28')
  })

  it('calcula os intervalos dos períodos pré-definidos', () => {
    expect(intervaloDoPeriodo('7d', '2026-12-02')).toEqual({ de: '2026-11-26', ate: '2026-12-02' })
    expect(intervaloDoPeriodo('30d', '2026-12-02')).toEqual({ de: '2026-11-03', ate: '2026-12-02' })
    expect(intervaloDoPeriodo('mes', '2026-12-02')).toEqual({ de: '2026-12-01', ate: '2026-12-02' })
    expect(intervaloDoPeriodo('mes-passado', '2026-03-15')).toEqual({ de: '2026-02-01', ate: '2026-02-28' })
  })

  it('converte data e hora de Brasília para o instante UTC e de volta', () => {
    expect(paraInstante('2026-12-10', '07:00')).toBe('2026-12-10T10:00:00.000Z')
    expect(paraInstante('2026-12-31', '23:30')).toBe('2027-01-01T02:30:00.000Z')
    expect(dataEHora('2027-01-01T02:30:00.000Z')).toEqual({ data: '2026-12-31', hora: '23:30' })
  })

  it('encontra a segunda-feira da semana, inclusive a partir de um domingo', () => {
    expect(inicioDaSemana('2026-12-10')).toBe('2026-12-07')
    expect(inicioDaSemana('2026-12-07')).toBe('2026-12-07')
    expect(inicioDaSemana('2026-12-13')).toBe('2026-12-07')
    expect(diasDaSemana('2026-12-28')).toEqual([
      '2026-12-28', '2026-12-29', '2026-12-30', '2026-12-31', '2027-01-01', '2027-01-02', '2027-01-03',
    ])
  })
})
