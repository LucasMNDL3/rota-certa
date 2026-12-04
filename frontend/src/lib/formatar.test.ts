import { describe, expect, it } from 'vitest'
import {
  formatarDataCurta,
  formatarDataLonga,
  formatarDuracao,
  formatarKm,
  formatarLitros,
  formatarMoeda,
  formatarPrecoLitro,
  formatarCustoPorKm,
  formatarPeriodo,
  lerDecimal,
  nomeCurto,
  paraCampo,
} from './formatar'

// Intl usa espaço não separável entre "R$" e o valor
const nbsp = (texto: string) => texto.replace(/\u00a0/g, ' ')

describe('formatação', () => {
  it('formata moeda, km e litros no padrão brasileiro', () => {
    expect(nbsp(formatarMoeda(1.22))).toBe('R$ 1,22')
    expect(nbsp(formatarMoeda(-14.5))).toBe('-R$ 14,50')
    expect(nbsp(formatarMoeda(null))).toBe('R$ 0,00')
    expect(formatarKm(7.4)).toBe('7,4 km')
    expect(formatarLitros(0.195)).toBe('0,195 L')
    expect(formatarPrecoLitro(6.29)).toBe('R$ 6,29')
    expect(formatarPrecoLitro(6.299)).toBe('R$ 6,299')
    expect(formatarCustoPorKm(0.1875)).toBe('R$ 0,1875/km')
    expect(formatarCustoPorKm(0.2)).toBe('R$ 0,20/km')
  })

  it('formata datas civis sem deslocar o dia pelo fuso', () => {
    expect(formatarDataLonga('2026-12-01')).toBe('Terça-feira, 1 de dezembro')
    expect(formatarDataCurta('2026-12-01')).toBe('Ter, 01 de dez')
  })

  it('formata duração em minutos e horas', () => {
    expect(formatarDuracao(14)).toBe('14 min')
    expect(formatarDuracao(60)).toBe('1 h')
    expect(formatarDuracao(65)).toBe('1 h 05 min')
  })
})

describe('lerDecimal', () => {
  it.each([
    ['6,29', 6.29],
    ['6.29', 6.29],
    [' 38 ', 38],
    ['1.234,56', 1234.56],
    ['R$ 12,00', 12],
  ])('lê "%s" como %d', (texto, esperado) => {
    expect(lerDecimal(texto)).toBe(esperado)
  })

  it.each(['', '   ', 'abc', '6,2,9', null, undefined])('rejeita %j', (texto) => {
    expect(lerDecimal(texto)).toBeNaN()
  })

  it('devolve o número no formato do campo', () => {
    expect(paraCampo(6.29)).toBe('6,29')
    expect(paraCampo(null)).toBe('')
  })
})

describe('horários e locais da viagem', () => {
  it('mostra o período no fuso de Brasília, num dia ou atravessando dias', () => {
    expect(formatarPeriodo('2026-12-10T10:00:00Z', '2026-12-10T21:00:00Z')).toBe('10/12, 07:00 às 18:00')
    expect(formatarPeriodo('2026-12-10T10:00:00Z', '2026-12-12T21:00:00Z')).toBe('10/12 07:00 a 12/12 18:00')
  })

  it('encurta o endereço para o nome do lugar', () => {
    expect(nomeCurto('Anápolis, GO, Brasil')).toBe('Anápolis')
    expect(nomeCurto('Anápolis - Centro (simulado)')).toBe('Anápolis - Centro')
  })
})

