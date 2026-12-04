import { describe, expect, it } from 'vitest'
import { cnhCobre, cnhVencidaEm } from './cnh'

describe('CNH', () => {
  it.each([
    ['B', 'B', true],
    ['B', 'C', false],
    ['D', 'C', true],
    ['E', 'D', true],
    ['A', 'B', false],
    ['AD', 'D', true],
  ] as const)('CNH %s dirige veículo que exige %s: %s', (motorista, exigida, esperado) => {
    expect(cnhCobre(motorista, exigida)).toBe(esperado)
  })

  it('vale até o fim do dia da validade', () => {
    expect(cnhVencidaEm('2026-12-10', '2026-12-10')).toBe(false)
    expect(cnhVencidaEm('2026-12-10', '2026-12-11')).toBe(true)
  })
})
