import { ChevronDown, LoaderCircle } from 'lucide-react'
import type { ReactNode } from 'react'

export interface OpcaoCelula {
  valor: string
  texto: string
  /** Opção visível mas que não pode ser escolhida (ocupado, CNH não cobre…) */
  desabilitada?: boolean
}

interface Props {
  /** Nome acessível: "Veículo da portaria 75" */
  rotulo: string
  valor: string
  opcoes: OpcaoCelula[]
  aoMudar: (valor: string) => void
  /** O que a célula mostra quando fechada: mais rico que o texto da opção */
  exibicao: ReactNode
  salvando?: boolean
  desabilitada?: boolean
  className?: string
}

/**
 * Célula de tabela que se troca como na planilha: um clique abre a lista e a escolha já é gravada.
 * Por baixo é um <select> nativo transparente sobre o conteúdo, então teclado, leitor de tela
 * e o seletor do celular funcionam como em qualquer lista.
 */
export function CelulaSelecao({ rotulo, valor, opcoes, aoMudar, exibicao, salvando, desabilitada, className = '' }: Props) {
  if (desabilitada) {
    return (
      <div className={`flex h-8 min-w-0 items-center px-1.5 ${className}`}>
        <span className="min-w-0 flex-1 truncate">{exibicao}</span>
      </div>
    )
  }
  return (
    <div
      className={`group relative flex h-8 min-w-0 items-center gap-1 rounded-md border border-transparent px-1.5 transition-colors hover:border-linha-forte hover:bg-white focus-within:border-marca focus-within:bg-white focus-within:ring-2 focus-within:ring-marca/25 ${className}`}
    >
      <span className="min-w-0 flex-1 truncate">{exibicao}</span>
      {salvando ? (
        <LoaderCircle className="size-3.5 shrink-0 animate-spin text-grafite-suave" aria-hidden="true" />
      ) : (
        <ChevronDown
          className="size-3.5 shrink-0 text-grafite-suave opacity-40 group-hover:opacity-100 group-focus-within:opacity-100"
          aria-hidden="true"
        />
      )}
      <select
        aria-label={rotulo}
        value={valor}
        disabled={salvando}
        onChange={(evento) => aoMudar(evento.target.value)}
        className="absolute inset-0 h-full w-full cursor-pointer appearance-none opacity-0 disabled:cursor-wait"
      >
        {opcoes.map((opcao) => (
          <option key={opcao.valor} value={opcao.valor} disabled={opcao.desabilitada}>
            {opcao.texto}
          </option>
        ))}
      </select>
    </div>
  )
}
