import { render, screen } from '@testing-library/react'
import { describe, expect, it } from 'vitest'
import { digitosLcd } from '../lib/lcd'
import { BombaDisplay } from './BombaDisplay'

describe('digitosLcd', () => {
  it('alinha à direita com dígitos apagados à esquerda, como numa bomba', () => {
    expect(digitosLcd(1.22, 2, 3)).toEqual({ aceso: '!!1.22', apagado: '888.88' })
  })

  it('cresce quando o número não cabe na largura mínima', () => {
    expect(digitosLcd(1234.5, 1, 2)).toEqual({ aceso: '1234.5', apagado: '8888.8' })
  })

  it('mostra o sinal de negativo ocupando uma posição', () => {
    expect(digitosLcd(-14.2, 2, 3)).toEqual({ aceso: '-14.20', apagado: '888.88' })
  })

  it('arredonda para as casas pedidas', () => {
    expect(digitosLcd(0.1954, 3).aceso).toBe('0.195')
  })
})

describe('BombaDisplay', () => {
  it('expõe os valores por extenso para leitores de tela', () => {
    render(
      <BombaDisplay
        legenda="Prévia da corrida"
        destaque={{ rotulo: 'Total a pagar', valor: 1.22, casas: 2, unidade: 'R$', acessivel: 'R$ 1,22' }}
        leituras={[{ rotulo: 'Litros', valor: 0.195, casas: 3, acessivel: '0,195 litros' }]}
      />,
    )

    expect(screen.getByRole('group', { name: 'Prévia da corrida' })).toBeInTheDocument()
    expect(screen.getByText('R$ 1,22')).toBeInTheDocument()
    expect(screen.getByText('0,195 litros')).toBeInTheDocument()
  })
})
