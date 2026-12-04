import type { SituacaoViagem } from '../../types/api'

/**
 * Cor de cada viagem na agenda: grafite para o que está marcado, laranja para o que está na rua agora
 * e cinza para o que já voltou. Cancelada não aparece.
 */
export const ESTILO_VIAGEM: Record<SituacaoViagem, { bloco: string; texto2: string; barra: string }> = {
  AGENDADA: { bloco: 'bg-grafite text-white hover:bg-grafite-profundo', texto2: 'text-white/70', barra: 'bg-grafite' },
  EM_ANDAMENTO: { bloco: 'bg-marca text-grafite-profundo hover:bg-marca-forte', texto2: 'text-grafite-profundo/75', barra: 'bg-marca' },
  CONCLUIDA: { bloco: 'bg-[#e7e8eb] text-grafite hover:bg-[#dddee2]', texto2: 'text-grafite-suave', barra: 'bg-linha-forte' },
  CANCELADA: { bloco: 'hidden', texto2: '', barra: 'bg-perigo' },
}
