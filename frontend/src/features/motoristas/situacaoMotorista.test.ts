import { describe, expect, it } from 'vitest'
import type { Afastamento, Viagem } from '../../types/api'
import { situacaoDoMotorista } from './situacaoMotorista'

const viagem = (motoristaId: string, saida: string, retorno: string): Viagem =>
  ({
    id: `${motoristaId}-${saida}`,
    situacao: 'AGENDADA',
    saida,
    retorno,
    motorista: { id: motoristaId, nome: 'João', telefone: null },
    veiculo: { id: 'v', prefixo: 'V-01', tipo: 'CARRO', modelo: null, placa: null, lugares: 4, categoriaCnh: 'B' },
    destinos: [{ endereco: 'Anápolis, GO', latitude: null, longitude: null }],
  }) as unknown as Viagem

const ferias: Afastamento = { id: 'a', motoristaId: 'maria', tipo: 'FERIAS', inicio: '2026-12-01', fim: '2026-12-20', observacao: null }

describe('situação do motorista hoje', () => {
  const agora = new Date('2026-12-10T14:00:00Z') // 11:00 em Brasília

  it('em viagem tem prioridade e diz quando volta', () => {
    const situacao = situacaoDoMotorista('joao', [viagem('joao', '2026-12-10T10:00:00Z', '2026-12-10T21:00:00Z')], [], agora)

    expect(situacao).toEqual({ tipo: 'em-viagem', texto: 'Em viagem: V-01 para Anápolis, volta às 18:00' })
  })

  it('afastado mostra o motivo e até quando', () => {
    expect(situacaoDoMotorista('maria', [], [ferias], agora)).toEqual({ tipo: 'afastado', texto: 'Férias até 20/12' })
  })

  it('escalado mais tarde mostra a hora da saída', () => {
    const situacao = situacaoDoMotorista('joao', [viagem('joao', '2026-12-10T17:00:00Z', '2026-12-10T21:00:00Z')], [], agora)

    expect(situacao).toEqual({ tipo: 'escalado', texto: 'Sai às 14:00 com V-01' })
  })

  it('sem nada, livre', () => {
    expect(situacaoDoMotorista('joao', [], [ferias], agora)).toEqual({ tipo: 'livre' })
  })
})
