import { describe, expect, it } from 'vitest'
import { guardarUltimoPreco, lerUltimoPreco } from './precosLitro'

describe('último preço do litro', () => {
  it('guarda um preço por combustível', () => {
    guardarUltimoPreco('ETANOL', 4.49)
    guardarUltimoPreco('GASOLINA', 6.29)

    expect(lerUltimoPreco('ETANOL')).toBe(4.49)
    expect(lerUltimoPreco('GASOLINA')).toBe(6.29)
  })

  it('devolve nulo quando não há preço salvo', () => {
    expect(lerUltimoPreco('DIESEL')).toBeNull()
  })
})
