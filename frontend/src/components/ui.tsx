import { LoaderCircle } from 'lucide-react'
import type { ButtonHTMLAttributes, InputHTMLAttributes, ReactNode, Ref, SelectHTMLAttributes } from 'react'
import { useId } from 'react'

/* ---------- Botão ---------- */

type VarianteBotao = 'primario' | 'secundario' | 'perigo' | 'discreto'

const ESTILOS_BOTAO: Record<VarianteBotao, string> = {
  primario: 'bg-placa text-white hover:bg-placa-escura disabled:bg-placa/50',
  secundario: 'bg-white text-asfalto border border-linha hover:border-asfalto-suave disabled:text-asfalto/50',
  perigo: 'bg-white text-prejuizo border border-prejuizo/40 hover:bg-prejuizo-claro',
  discreto: 'text-asfalto-suave hover:text-asfalto hover:bg-black/5',
}

interface PropsBotao extends ButtonHTMLAttributes<HTMLButtonElement> {
  variante?: VarianteBotao
  carregando?: boolean
  largo?: boolean
  icone?: ReactNode
}

export function Botao({ variante = 'primario', carregando, largo, icone, children, className = '', disabled, ...resto }: PropsBotao) {
  return (
    <button
      type="button"
      {...resto}
      disabled={disabled || carregando}
      aria-busy={carregando || undefined}
      className={`inline-flex min-h-12 items-center justify-center gap-2 rounded-lg px-5 font-semibold transition-colors disabled:cursor-not-allowed ${ESTILOS_BOTAO[variante]} ${largo ? 'w-full' : ''} ${className}`}
    >
      {carregando ? <LoaderCircle className="size-5 animate-spin" aria-hidden="true" /> : icone}
      {children}
    </button>
  )
}

/* ---------- Campo de texto ---------- */

interface PropsCampo extends InputHTMLAttributes<HTMLInputElement> {
  rotulo: string
  erro?: string
  dica?: string
  prefixo?: string
  sufixo?: string
  ref?: Ref<HTMLInputElement>
}

export function Campo({ rotulo, erro, dica, prefixo, sufixo, className = '', id, ...resto }: PropsCampo) {
  const gerado = useId()
  const idCampo = id ?? gerado
  const idAjuda = `${idCampo}-ajuda`
  return (
    <div className={className}>
      <label htmlFor={idCampo} className="mb-1.5 block text-sm font-semibold">
        {rotulo}
      </label>
      <div
        className={`flex min-h-12 items-center rounded-lg border bg-white focus-within:border-placa focus-within:ring-2 focus-within:ring-placa/20 ${erro ? 'border-prejuizo' : 'border-linha'}`}
      >
        {prefixo && <span className="pl-3 text-asfalto-suave">{prefixo}</span>}
        <input
          id={idCampo}
          aria-invalid={erro ? true : undefined}
          aria-describedby={erro || dica ? idAjuda : undefined}
          className="h-12 w-full min-w-0 rounded-lg bg-transparent px-3 text-base outline-none placeholder:text-asfalto-suave/60"
          {...resto}
        />
        {sufixo && <span className="pr-3 text-sm text-asfalto-suave">{sufixo}</span>}
      </div>
      {(erro || dica) && (
        <p id={idAjuda} className={`mt-1.5 text-sm ${erro ? 'text-prejuizo' : 'text-asfalto-suave'}`}>
          {erro ?? dica}
        </p>
      )}
    </div>
  )
}

/* ---------- Lista de seleção ---------- */

interface PropsSelecao extends SelectHTMLAttributes<HTMLSelectElement> {
  rotulo: string
  erro?: string
  ref?: Ref<HTMLSelectElement>
}

export function Selecao({ rotulo, erro, children, className = '', id, ...resto }: PropsSelecao) {
  const gerado = useId()
  const idCampo = id ?? gerado
  return (
    <div className={className}>
      <label htmlFor={idCampo} className="mb-1.5 block text-sm font-semibold">
        {rotulo}
      </label>
      <select
        id={idCampo}
        aria-invalid={erro ? true : undefined}
        className={`h-12 w-full rounded-lg border bg-white px-3 text-base outline-none focus:border-placa focus:ring-2 focus:ring-placa/20 ${erro ? 'border-prejuizo' : 'border-linha'}`}
        {...resto}
      >
        {children}
      </select>
      {erro && <p className="mt-1.5 text-sm text-prejuizo">{erro}</p>}
    </div>
  )
}

/* ---------- Opções em botões (rádio) ---------- */

interface PropsOpcoes<T extends string> {
  rotulo: string
  opcoes: { valor: T; nome: string }[]
  valor: T | null | undefined
  aoMudar: (valor: T) => void
  erro?: string
  /** Permite desmarcar a opção escolhida */
  opcional?: boolean
}

export function Opcoes<T extends string>({ rotulo, opcoes, valor, aoMudar, erro, opcional }: PropsOpcoes<T>) {
  return (
    <fieldset>
      <legend className="mb-1.5 text-sm font-semibold">{rotulo}</legend>
      <div className="flex flex-wrap gap-2" role="radiogroup">
        {opcoes.map((opcao) => {
          const marcado = opcao.valor === valor
          return (
            <button
              key={opcao.valor}
              type="button"
              role="radio"
              aria-checked={marcado}
              onClick={() => aoMudar(marcado && opcional ? ('' as T) : opcao.valor)}
              className={`min-h-11 rounded-full border px-4 text-sm font-semibold transition-colors ${
                marcado
                  ? 'border-placa bg-placa text-white'
                  : 'border-linha bg-white text-asfalto hover:border-asfalto-suave'
              }`}
            >
              {opcao.nome}
            </button>
          )
        })}
      </div>
      {erro && <p className="mt-1.5 text-sm text-prejuizo">{erro}</p>}
    </fieldset>
  )
}

/* ---------- Estados de tela ---------- */

export function Carregando({ texto = 'Carregando…' }: { texto?: string }) {
  return (
    <div className="flex items-center justify-center gap-2 py-12 text-asfalto-suave" role="status">
      <LoaderCircle className="size-5 animate-spin" aria-hidden="true" />
      {texto}
    </div>
  )
}

export function Aviso({ tom = 'erro', children }: { tom?: 'erro' | 'atencao' | 'sucesso'; children: ReactNode }) {
  const estilos = {
    erro: 'border-prejuizo/40 bg-prejuizo-claro text-prejuizo',
    atencao: 'border-faixa bg-faixa-clara text-asfalto',
    sucesso: 'border-placa/40 bg-placa-clara text-placa-escura',
  }
  return (
    <div role={tom === 'erro' ? 'alert' : 'status'} className={`rounded-lg border px-4 py-3 text-sm ${estilos[tom]}`}>
      {children}
    </div>
  )
}

export function Vazio({ titulo, texto, acao }: { titulo: string; texto: string; acao?: ReactNode }) {
  return (
    <div className="rounded-xl border border-dashed border-asfalto-suave/40 px-5 py-8 text-center">
      <p className="text-lg font-bold">{titulo}</p>
      <p className="mx-auto mt-1 max-w-sm text-asfalto-suave">{texto}</p>
      {acao && <div className="mt-5">{acao}</div>}
    </div>
  )
}

export function Superficie({ children, className = '' }: { children: ReactNode; className?: string }) {
  return <section className={`rounded-xl border border-linha bg-white ${className}`}>{children}</section>
}

/** Valor em reais colorido: verde se positivo, vermelho se negativo. */
export function ValorComSinal({ valor, children }: { valor: number; children: ReactNode }) {
  const cor = valor < 0 ? 'text-prejuizo' : valor > 0 ? 'text-placa' : 'text-asfalto'
  return <span className={`font-bold ${cor}`}>{children}</span>
}

/* ---------- Selo (situação, status) ---------- */

type TomSelo = 'neutro' | 'placa' | 'faixa' | 'prejuizo'

const ESTILOS_SELO: Record<TomSelo, string> = {
  neutro: 'bg-concreto text-asfalto-suave',
  placa: 'bg-placa-clara text-placa-escura',
  faixa: 'bg-faixa-clara text-asfalto',
  prejuizo: 'bg-prejuizo-claro text-prejuizo',
}

export function Selo({ tom = 'neutro', children }: { tom?: TomSelo; children: ReactNode }) {
  return (
    <span className={`inline-flex items-center rounded-full px-2.5 py-0.5 text-xs font-bold ${ESTILOS_SELO[tom]}`}>
      {children}
    </span>
  )
}

/* ---------- Cabeçalho de página ---------- */

export function CabecalhoDePagina({ titulo, descricao, acoes }: { titulo: string; descricao?: ReactNode; acoes?: ReactNode }) {
  return (
    <div className="flex flex-wrap items-end justify-between gap-3">
      <div className="min-w-0">
        <h1 className="text-3xl font-extrabold tracking-tight">{titulo}</h1>
        {descricao && <p className="mt-1 text-asfalto-suave">{descricao}</p>}
      </div>
      {acoes && <div className="flex flex-wrap gap-2">{acoes}</div>}
    </div>
  )
}
