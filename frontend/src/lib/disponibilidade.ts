import type { TomSituacao } from '../components/Situacao'
import type { Afastamento, Indisponibilidade, Motorista, SituacaoViagem, Veiculo, Viagem } from '../types/api'
import { cnhCobre, cnhVencidaEm } from './cnh'
import { dataEHora, somarDias } from './datas'
import { NOMES_AFASTAMENTO, descreverDestinos, formatarDiaHora, formatarDiaMes, formatarHora } from './formatar'

/**
 * Quem está livre num horário, calculado na tela a partir das viagens, dos afastamentos e da situação
 * marcada à mão nos veículos. É o mesmo raciocínio da API (que confere de novo ao salvar): aqui serve
 * para mostrar a situação e apagar das listas quem não pode ser escolhido.
 */

/** Horário em instantes ISO (UTC), como a API devolve. */
export interface Intervalo {
  saida: string
  retorno: string
}

export interface SituacaoCalculada {
  tom: TomSituacao
  rotulo: string
  detalhe?: string
  /** Viagem que ocupa o recurso, quando é o caso */
  viagem?: Viagem
}

const ms = (instante: string) => new Date(instante).getTime()

/** O período inclui a saída e exclui o retorno: quem volta às 12:00 não choca com quem sai às 12:00. */
export const cruzam = (a: Intervalo, b: Intervalo) => ms(a.saida) < ms(b.retorno) && ms(b.saida) < ms(a.retorno)

export const TOM_DA_VIAGEM: Record<SituacaoViagem, TomSituacao> = {
  AGENDADA: 'agendada',
  EM_ANDAMENTO: 'andamento',
  CONCLUIDA: 'concluida',
  CANCELADA: 'cancelada',
}

const valendo = (viagem: Viagem) => viagem.situacao !== 'CANCELADA'

/** "Portaria 75, Anápolis, volta 18:00" (ou "volta 12/12 18:00" se voltar em outro dia). */
export function descreverOcupacao(viagem: Viagem, referencia: Intervalo): string {
  const mesmoDia = dataEHora(viagem.retorno).data === dataEHora(referencia.saida).data
  const volta = mesmoDia ? formatarHora(viagem.retorno) : formatarDiaHora(viagem.retorno)
  return [viagem.portaria && `Portaria ${viagem.portaria}`, descreverDestinos(viagem.destinos), `volta ${volta}`]
    .filter(Boolean)
    .join(', ')
}

export function indisponibilidadeCruza(marcada: Indisponibilidade, intervalo: Intervalo): boolean {
  return ms(marcada.desde) < ms(intervalo.retorno) && (marcada.ate === null || ms(marcada.ate) > ms(intervalo.saida))
}

function descreverIndisponibilidade(marcada: Indisponibilidade): string {
  if (marcada.motivo === 'MANUTENCAO') {
    return marcada.ate ? `Previsão de volta ${formatarDiaHora(marcada.ate)}` : 'Sem previsão de volta'
  }
  return `Fora da agenda desde ${formatarDiaHora(marcada.desde)}`
}

/** Próxima saída no mesmo dia, para avisar "Livre até 15:00". */
function livreAte(viagens: Viagem[], intervalo: Intervalo): string | undefined {
  const dia = dataEHora(intervalo.retorno).data
  const proxima = viagens
    .filter((viagem) => valendo(viagem) && ms(viagem.saida) >= ms(intervalo.retorno) && dataEHora(viagem.saida).data === dia)
    .sort((a, b) => ms(a.saida) - ms(b.saida))[0]
  if (!proxima) return undefined
  return `Livre até ${formatarHora(proxima.saida)}${proxima.portaria ? ` (portaria ${proxima.portaria})` : ''}`
}

export function situacaoDoVeiculo(veiculo: Veiculo, intervalo: Intervalo, viagens: Viagem[]): SituacaoCalculada {
  if (!veiculo.ativo) return { tom: 'inativo', rotulo: 'Desativado' }
  const doVeiculo = viagens.filter((viagem) => viagem.veiculo.id === veiculo.id)
  const emViagem = doVeiculo.find((viagem) => valendo(viagem) && cruzam(viagem, intervalo))
  if (emViagem) {
    return { tom: 'ocupado', rotulo: 'Em viagem', detalhe: descreverOcupacao(emViagem, intervalo), viagem: emViagem }
  }
  const marcada = veiculo.indisponibilidade
  if (marcada && indisponibilidadeCruza(marcada, intervalo)) {
    return marcada.motivo === 'MANUTENCAO'
      ? { tom: 'manutencao', rotulo: 'Manutenção', detalhe: descreverIndisponibilidade(marcada) }
      : { tom: 'ocupado', rotulo: 'Em uso', detalhe: descreverIndisponibilidade(marcada) }
  }
  return { tom: 'disponivel', rotulo: 'Disponível', detalhe: livreAte(doVeiculo, intervalo) }
}

/** Afastamento que pega algum dia do intervalo (afastamentos contam em dias inteiros). */
function afastamentoNoIntervalo(motoristaId: string, intervalo: Intervalo, afastamentos: Afastamento[]) {
  const primeiro = dataEHora(intervalo.saida).data
  const ultimo = dataEHora(new Date(ms(intervalo.retorno) - 1).toISOString()).data
  return afastamentos.find((item) => item.motoristaId === motoristaId && item.inicio <= ultimo && item.fim >= primeiro)
}

export function situacaoDoMotorista(
  motorista: Motorista,
  intervalo: Intervalo,
  viagens: Viagem[],
  afastamentos: Afastamento[],
): SituacaoCalculada {
  if (!motorista.ativo) return { tom: 'inativo', rotulo: 'Desativado' }
  const doMotorista = viagens.filter((viagem) => viagem.motorista.id === motorista.id)
  const emViagem = doMotorista.find((viagem) => valendo(viagem) && cruzam(viagem, intervalo))
  if (emViagem) {
    return {
      tom: 'ocupado',
      rotulo: 'Em viagem',
      detalhe: `${emViagem.veiculo.prefixo}, ${descreverOcupacao(emViagem, intervalo)}`,
      viagem: emViagem,
    }
  }
  const afastamento = afastamentoNoIntervalo(motorista.id, intervalo, afastamentos)
  if (afastamento) {
    return {
      tom: 'afastado',
      rotulo: NOMES_AFASTAMENTO[afastamento.tipo],
      detalhe: `Volta em ${formatarDiaMes(somarDias(afastamento.fim, 1))}`,
    }
  }
  const ultimoDia = dataEHora(intervalo.retorno).data
  if (cnhVencidaEm(motorista.validadeCnh, ultimoDia)) {
    return { tom: 'conferir', rotulo: 'Conferir CNH', detalhe: `Venceu em ${formatarDiaMes(motorista.validadeCnh)}` }
  }
  return { tom: 'disponivel', rotulo: 'Disponível', detalhe: livreAte(doMotorista, intervalo) }
}

/**
 * Por que o veículo não pode entrar nesta viagem, ou nulo se pode: outra viagem no horário, em uso ou
 * em manutenção, ou lugares de menos. Usado nas listas da tabela de portarias.
 */
export function bloqueioDoVeiculo(veiculo: Veiculo, viagem: Viagem, viagens: Viagem[]): string | null {
  const outra = viagens.find(
    (item) => item.id !== viagem.id && valendo(item) && item.veiculo.id === veiculo.id && cruzam(item, viagem),
  )
  if (outra) return outra.portaria ? `em uso na portaria ${outra.portaria}` : `em uso até ${formatarDiaHora(outra.retorno)}`
  if (veiculo.indisponibilidade && indisponibilidadeCruza(veiculo.indisponibilidade, viagem)) {
    return veiculo.indisponibilidade.motivo === 'MANUTENCAO' ? 'em manutenção' : 'em uso fora da agenda'
  }
  if (viagem.passageiros.length > veiculo.lugares) return `cabem ${veiculo.lugares} passageiros`
  return null
}

export function bloqueioDoMotorista(
  motorista: Motorista,
  viagem: Viagem,
  viagens: Viagem[],
  afastamentos: Afastamento[],
): string | null {
  const outra = viagens.find(
    (item) => item.id !== viagem.id && valendo(item) && item.motorista.id === motorista.id && cruzam(item, viagem),
  )
  if (outra) return outra.portaria ? `na portaria ${outra.portaria}` : `em viagem até ${formatarDiaHora(outra.retorno)}`
  const afastamento = afastamentoNoIntervalo(motorista.id, viagem, afastamentos)
  if (afastamento) return NOMES_AFASTAMENTO[afastamento.tipo].toLowerCase()
  if (!cnhCobre(motorista.categoriaCnh, viagem.veiculo.categoriaCnh)) {
    return `CNH ${motorista.categoriaCnh}, o ${viagem.veiculo.prefixo} exige ${viagem.veiculo.categoriaCnh}`
  }
  if (cnhVencidaEm(motorista.validadeCnh, dataEHora(viagem.retorno).data)) return 'CNH vencida'
  return null
}

/** Veículo sugerido para o motorista: o preferido; sem preferência, o que ele mais usou. */
export const veiculoSugerido = (motorista: Motorista) => motorista.veiculoPreferidoId ?? motorista.veiculoMaisUsadoId
