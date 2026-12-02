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
  lerInteiro,
  lerDecimal,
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

  it('lê inteiros com ou sem separador de milhar', () => {
    expect(lerInteiro('12.000')).toBe(12000)
    expect(lerInteiro(' 1000 ')).toBe(1000)
    expect(lerInteiro('12,5')).toBeNaN()
    expect(lerInteiro('')).toBeNaN()
  })

  it('devolve o número no formato do campo', () => {
    expect(paraCampo(6.29)).toBe('6,29')
    expect(paraCampo(null)).toBe('')
  })
})
