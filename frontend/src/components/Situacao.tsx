import type { ReactNode } from 'react'

/**
 * Situação de um veículo, motorista ou viagem: forma + cor + texto, para não depender só da cor.
 * - círculo cheio verde: disponível
 * - quadrado vermelho: ocupado (em viagem ou em uso)
 * - triângulo âmbar: manutenção
 * - losango âmbar: conferir (CNH vencida, cadastro incompleto)
 * - quadrado hachurado: afastado
 * - círculo vazado: agendada; círculo laranja: em andamento; traço cinza: concluída; X vermelho: cancelada
 */
export type TomSituacao =
  | 'disponivel'
  | 'ocupado'
  | 'manutencao'
  | 'conferir'
  | 'afastado'
  | 'agendada'
  | 'andamento'
  | 'concluida'
  | 'cancelada'
  | 'inativo'

const COR_TEXTO: Record<TomSituacao, string> = {
  disponivel: 'text-sucesso',
  ocupado: 'text-perigo',
  manutencao: 'text-alerta',
  conferir: 'text-alerta',
  afastado: 'text-grafite',
  agendada: 'text-grafite',
  andamento: 'text-marca-texto',
  concluida: 'text-grafite-suave',
  cancelada: 'text-perigo',
  inativo: 'text-grafite-suave',
}

function Marca({ tom }: { tom: TomSituacao }) {
  const comum = { width: 10, height: 10, viewBox: '0 0 10 10', 'aria-hidden': true, className: 'shrink-0' } as const
  switch (tom) {
    case 'disponivel':
      return <svg {...comum}><circle cx="5" cy="5" r="4.5" fill="var(--color-sucesso)" /></svg>
    case 'ocupado':
      return <svg {...comum}><rect x="0.5" y="0.5" width="9" height="9" fill="var(--color-perigo)" /></svg>
    case 'manutencao':
      return <svg {...comum}><path d="M5 0.5 9.5 9.5H0.5Z" fill="var(--color-manutencao)" /></svg>
    case 'conferir':
      return <svg {...comum}><path d="M5 0.3 9.7 5 5 9.7 0.3 5Z" fill="var(--color-manutencao)" /></svg>
    case 'afastado':
      return (
        <svg {...comum}>
          <rect x="0.5" y="0.5" width="9" height="9" fill="none" stroke="var(--color-grafite)" />
          <path d="M0.5 6.5 6.5 0.5M3.5 9.5 9.5 3.5" stroke="var(--color-grafite)" />
        </svg>
      )
    case 'agendada':
      return <svg {...comum}><circle cx="5" cy="5" r="4" fill="none" stroke="var(--color-grafite)" strokeWidth="1.5" /></svg>
    case 'andamento':
      return <svg {...comum}><circle cx="5" cy="5" r="4.5" fill="var(--color-marca)" /></svg>
    case 'concluida':
      return <svg {...comum}><rect x="0.5" y="4" width="9" height="2" fill="var(--color-grafite-suave)" /></svg>
    case 'cancelada':
      return <svg {...comum}><path d="M1 1 9 9M9 1 1 9" stroke="var(--color-perigo)" strokeWidth="2" /></svg>
    case 'inativo':
      return <svg {...comum}><circle cx="5" cy="5" r="4" fill="none" stroke="var(--color-grafite-suave)" strokeDasharray="2 1.5" /></svg>
  }
}

export function IndicadorDeSituacao({
  tom,
  rotulo,
  detalhe,
  className = '',
}: {
  tom: TomSituacao
  rotulo: string
  /** Segunda linha: portaria e destino, motivo, previsão de volta */
  detalhe?: ReactNode
  className?: string
}) {
  return (
    <span className={`flex min-w-0 flex-col ${className}`}>
      <span className={`inline-flex items-center gap-1.5 font-semibold whitespace-nowrap ${COR_TEXTO[tom]}`}>
        <Marca tom={tom} />
        {rotulo}
      </span>
      {detalhe && <span className="truncate pl-4 text-xs text-grafite-suave">{detalhe}</span>}
    </span>
  )
}
