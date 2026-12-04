import { NOMES_AFASTAMENTO, descreverDestinos, formatarDiaMes, formatarHora } from '../../lib/formatar'
import type { Afastamento, Viagem } from '../../types/api'

export type SituacaoMotorista =
  | { tipo: 'em-viagem'; texto: string }
  | { tipo: 'afastado'; texto: string }
  | { tipo: 'escalado'; texto: string }
  | { tipo: 'livre' }

/**
 * Como o motorista está hoje, a partir das viagens e afastamentos do dia.
 * Prioridade: em viagem agora, afastado, escalado mais tarde, livre.
 */
export function situacaoDoMotorista(
  motoristaId: string,
  viagensDeHoje: Viagem[],
  afastamentosDeHoje: Afastamento[],
  agora: Date = new Date(),
): SituacaoMotorista {
  const doMotorista = viagensDeHoje
    .filter((viagem) => viagem.motorista.id === motoristaId && viagem.situacao !== 'CANCELADA')
    .sort((a, b) => a.saida.localeCompare(b.saida))
  const instante = agora.getTime()

  const emViagem = doMotorista.find(
    (viagem) => new Date(viagem.saida).getTime() <= instante && instante < new Date(viagem.retorno).getTime(),
  )
  if (emViagem) {
    return {
      tipo: 'em-viagem',
      texto: `Em viagem: ${emViagem.veiculo.prefixo} para ${descreverDestinos(emViagem.destinos)}, volta às ${formatarHora(emViagem.retorno)}`,
    }
  }

  const afastamento = afastamentosDeHoje.find((item) => item.motoristaId === motoristaId)
  if (afastamento) {
    return {
      tipo: 'afastado',
      texto: `${NOMES_AFASTAMENTO[afastamento.tipo]} até ${formatarDiaMes(afastamento.fim)}`,
    }
  }

  const proxima = doMotorista.find((viagem) => new Date(viagem.saida).getTime() > instante)
  if (proxima) {
    return { tipo: 'escalado', texto: `Sai às ${formatarHora(proxima.saida)} com ${proxima.veiculo.prefixo}` }
  }
  return { tipo: 'livre' }
}
