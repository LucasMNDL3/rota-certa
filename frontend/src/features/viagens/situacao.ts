import type { TomSelo } from '../../components/ui'
import type { SituacaoViagem } from '../../types/api'

/** Tom do selo de cada situação: em andamento em laranja (o que está na rua agora), concluída em verde, cancelada em vermelho. */
export const TOM_SITUACAO: Record<SituacaoViagem, TomSelo> = {
  AGENDADA: 'neutro',
  EM_ANDAMENTO: 'marca',
  CONCLUIDA: 'sucesso',
  CANCELADA: 'perigo',
}
