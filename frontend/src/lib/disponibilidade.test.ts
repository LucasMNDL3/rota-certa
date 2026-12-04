import { describe, expect, it } from 'vitest'
import type { Afastamento, Motorista, Veiculo, Viagem } from '../types/api'
import {
  bloqueioDoMotorista,
  bloqueioDoVeiculo,
  cruzam,
  situacaoDoMotorista,
  situacaoDoVeiculo,
  veiculoSugerido,
} from './disponibilidade'

const veiculo = (id: string, extra: Partial<Veiculo> = {}): Veiculo =>
  ({
    id,
    prefixo: id.toUpperCase(),
    tipo: 'CARRO',
    lugares: 4,
    categoriaCnh: 'B',
    ativo: true,
    indisponibilidade: null,
    ...extra,
  }) as Veiculo

const motorista = (id: string, extra: Partial<Motorista> = {}): Motorista =>
  ({
    id,
    nome: id,
    categoriaCnh: 'B',
    validadeCnh: '2031-12-31',
    ativo: true,
    veiculoPreferidoId: null,
    veiculoMaisUsadoId: null,
    ...extra,
  }) as Motorista

const viagem = (id: string, veiculoId: string, motoristaId: string, saida: string, retorno: string, extra: Partial<Viagem> = {}) =>
  ({
    id,
    portaria: null,
    situacao: 'AGENDADA',
    saida,
    retorno,
    veiculo: { id: veiculoId, prefixo: veiculoId.toUpperCase(), tipo: 'CARRO', modelo: null, placa: null, lugares: 4, categoriaCnh: 'B' },
    motorista: { id: motoristaId, nome: motoristaId, telefone: null },
    passageiros: [],
    destinos: [{ endereco: 'Anápolis, GO', latitude: null, longitude: null }],
    ...extra,
  }) as unknown as Viagem

/** 10/12 das 08:00 às 12:00 em Brasília */
const MANHA = { saida: '2026-12-10T11:00:00Z', retorno: '2026-12-10T15:00:00Z' }

describe('horários que se cruzam', () => {
  it('voltar às 12:00 e sair às 12:00 não é choque', () => {
    expect(cruzam(MANHA, { saida: '2026-12-10T15:00:00Z', retorno: '2026-12-10T18:00:00Z' })).toBe(false)
    expect(cruzam(MANHA, { saida: '2026-12-10T14:59:00.000Z', retorno: '2026-12-10T18:00:00Z' })).toBe(true)
  })
})

describe('situação do veículo num horário', () => {
  it('em viagem mostra portaria, destino e a hora da volta', () => {
    const ocupando = viagem('t1', 'cr-01', 'joao', '2026-12-10T10:00:00Z', '2026-12-10T21:00:00Z', { portaria: '75' })

    expect(situacaoDoVeiculo(veiculo('cr-01'), MANHA, [ocupando])).toMatchObject({
      tom: 'ocupado',
      rotulo: 'Em viagem',
      detalhe: 'Portaria 75, Anápolis, volta 18:00',
    })
  })

  it('viagem cancelada não ocupa', () => {
    const cancelada = viagem('t1', 'cr-01', 'joao', MANHA.saida, MANHA.retorno, { situacao: 'CANCELADA' })

    expect(situacaoDoVeiculo(veiculo('cr-01'), MANHA, [cancelada]).tom).toBe('disponivel')
  })

  it('manutenção marcada à mão mostra a previsão de volta', () => {
    const naOficina = veiculo('van-01', {
      indisponibilidade: { motivo: 'MANUTENCAO', desde: '2026-12-09T12:00:00Z', ate: '2026-12-11T21:00:00Z' },
    })

    expect(situacaoDoVeiculo(naOficina, MANHA, [])).toEqual({
      tom: 'manutencao',
      rotulo: 'Manutenção',
      detalhe: 'Previsão de volta 11/12 18:00',
    })
  })

  it('manutenção que termina antes do horário não atrapalha', () => {
    const liberada = veiculo('van-01', {
      indisponibilidade: { motivo: 'MANUTENCAO', desde: '2026-12-09T12:00:00Z', ate: MANHA.saida },
    })

    expect(situacaoDoVeiculo(liberada, MANHA, []).tom).toBe('disponivel')
  })

  it('livre agora, mas com saída mais tarde no mesmo dia', () => {
    const tarde = viagem('t2', 'cr-01', 'joao', '2026-12-10T18:00:00Z', '2026-12-10T21:00:00Z', { portaria: '77' })

    expect(situacaoDoVeiculo(veiculo('cr-01'), MANHA, [tarde])).toEqual({
      tom: 'disponivel',
      rotulo: 'Disponível',
      detalhe: 'Livre até 15:00 (portaria 77)',
    })
  })
})

describe('situação do motorista num horário', () => {
  const ferias: Afastamento = { id: 'a', motoristaId: 'maria', tipo: 'FERIAS', inicio: '2026-12-08', fim: '2026-12-12', observacao: null }

  it('afastado mostra o motivo e o dia da volta', () => {
    expect(situacaoDoMotorista(motorista('maria'), MANHA, [], [ferias])).toEqual({
      tom: 'afastado',
      rotulo: 'Férias',
      detalhe: 'Volta em 13/12',
    })
  })

  it('CNH vencida pede conferência', () => {
    expect(situacaoDoMotorista(motorista('joao', { validadeCnh: '2026-12-01' }), MANHA, [], [])).toMatchObject({
      tom: 'conferir',
      detalhe: 'Venceu em 01/12',
    })
  })

  it('em viagem diz o veículo', () => {
    const ocupando = viagem('t1', 'cr-01', 'joao', MANHA.saida, MANHA.retorno)

    expect(situacaoDoMotorista(motorista('joao'), MANHA, [ocupando], []).detalhe).toBe('CR-01, Anápolis, volta 12:00')
  })
})

describe('quem pode entrar numa portaria', () => {
  const portaria = viagem('t1', 'cr-01', 'joao', MANHA.saida, MANHA.retorno, { portaria: '75' })

  it('veículo em outra portaria no mesmo horário fica bloqueado', () => {
    const outra = viagem('t2', 'van-01', 'maria', '2026-12-10T13:00:00Z', '2026-12-10T20:00:00Z', { portaria: '76' })

    expect(bloqueioDoVeiculo(veiculo('van-01'), portaria, [portaria, outra])).toBe('em uso na portaria 76')
    expect(bloqueioDoVeiculo(veiculo('cr-01'), portaria, [portaria, outra])).toBeNull()
  })

  it('motorista sem a CNH exigida pelo veículo da portaria fica bloqueado', () => {
    const doCaminhao = viagem('t3', 'cm-01', 'joao', MANHA.saida, MANHA.retorno, {
      veiculo: { id: 'cm-01', prefixo: 'CM-01', tipo: 'CAMINHAO', modelo: null, placa: null, lugares: 2, categoriaCnh: 'C' },
    })

    expect(bloqueioDoMotorista(motorista('ana'), doCaminhao, [doCaminhao], [])).toBe('CNH B, o CM-01 exige C')
  })
})

describe('veículo sugerido', () => {
  it('o preferido vem antes do mais usado', () => {
    expect(veiculoSugerido(motorista('joao', { veiculoPreferidoId: 'a', veiculoMaisUsadoId: 'b' }))).toBe('a')
    expect(veiculoSugerido(motorista('joao', { veiculoMaisUsadoId: 'b' }))).toBe('b')
  })
})
