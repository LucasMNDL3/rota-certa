import type { SituacaoViagem } from '../../types/api'

/** Tom do selo de cada situação: concluída em verde, em andamento em amarelo, cancelada em vermelho. */
export const TOM_SITUACAO: Record<SituacaoViagem, 'neutro' | 'placa' | 'faixa' | 'prejuizo'> = {
  AGENDADA: 'neutro',
  EM_ANDAMENTO: 'faixa',
  CONCLUIDA: 'placa',
  CANCELADA: 'prejuizo',
}
