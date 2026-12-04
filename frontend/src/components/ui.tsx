import { LoaderCircle, Search, X } from 'lucide-react'
import type { ButtonHTMLAttributes, InputHTMLAttributes, ReactNode, Ref, SelectHTMLAttributes } from 'react'
import { useId } from 'react'
import { estiloBotao, type VarianteBotao } from './estiloBotao'

/* ---------- Botão ---------- */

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
      className={estiloBotao(variante, `${largo ? 'w-full' : ''} ${className}`)}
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
      <label htmlFor={idCampo} className="mb-1 block text-sm font-semibold">
        {rotulo}
      </label>
      <div
        className={`flex min-h-11 items-center rounded-lg border bg-white transition-colors focus-within:border-marca focus-within:ring-3 focus-within:ring-marca/20 md:min-h-9 ${erro ? 'border-perigo' : 'border-linha-forte hover:border-grafite-suave'}`}
      >
        {prefixo && <span className="pl-3 text-grafite-suave">{prefixo}</span>}
        <input
          id={idCampo}
          aria-invalid={erro ? true : undefined}
          aria-describedby={erro || dica ? idAjuda : undefined}
          className="h-11 w-full min-w-0 rounded-lg bg-transparent px-3 text-base outline-none placeholder:text-grafite-suave/60 md:h-9 md:text-[0.9375rem]"
          {...resto}
        />
        {sufixo && <span className="pr-3 text-sm text-grafite-suave">{sufixo}</span>}
      </div>
      {(erro || dica) && (
        <p id={idAjuda} className={`mt-1.5 text-sm ${erro ? 'text-perigo' : 'text-grafite-suave'}`}>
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
      <label htmlFor={idCampo} className="mb-1 block text-sm font-semibold">
        {rotulo}
      </label>
      <select
        id={idCampo}
        aria-invalid={erro ? true : undefined}
        className={`h-11 w-full rounded-lg border bg-white px-3 text-base outline-none transition-colors focus:border-marca focus:ring-3 focus:ring-marca/20 md:h-9 md:text-[0.9375rem] ${erro ? 'border-perigo' : 'border-linha-forte hover:border-grafite-suave'}`}
        {...resto}
      >
        {children}
      </select>
      {erro && <p className="mt-1.5 text-sm text-perigo">{erro}</p>}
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
      <legend className="mb-1 text-sm font-semibold">{rotulo}</legend>
      <Segmentado
        rotulo={rotulo}
        opcoes={opcoes}
        valor={valor}
        aoMudar={(novo) => aoMudar(novo === valor && opcional ? ('' as T) : novo)}
      />
      {erro && <p className="mt-1.5 text-sm text-perigo">{erro}</p>}
    </fieldset>
  )
}

/* ---------- Controle segmentado (filtros e escolhas curtas) ---------- */

interface PropsSegmentado<T extends string> {
  /** Nome acessível do grupo */
  rotulo: string
  opcoes: { valor: T; nome: ReactNode; contagem?: number }[]
  valor: T | null | undefined
  aoMudar: (valor: T) => void
  className?: string
}

/**
 * Botões colados, um só marcado: o filtro "Ativos | Desativados", "Semana | Dia".
 * A contagem opcional aparece ao lado do nome, como nas abas de uma planilha com totais.
 */
export function Segmentado<T extends string>({ rotulo, opcoes, valor, aoMudar, className = '' }: PropsSegmentado<T>) {
  return (
    <div
      role="radiogroup"
      aria-label={rotulo}
      className={`inline-flex max-w-full overflow-x-auto rounded-lg border border-linha-forte bg-white p-0.5 ${className}`}
    >
      {opcoes.map((opcao) => {
        const marcado = opcao.valor === valor
        return (
          <button
            key={opcao.valor}
            type="button"
            role="radio"
            aria-checked={marcado}
            onClick={() => aoMudar(opcao.valor)}
            className={`flex min-h-10 shrink-0 items-center gap-1.5 whitespace-nowrap rounded-md px-3 text-sm font-semibold transition-colors md:min-h-8 ${
              marcado ? 'bg-grafite text-white' : 'text-grafite-suave hover:bg-fundo hover:text-grafite'
            }`}
          >
            {opcao.nome}
            {opcao.contagem !== undefined && (
              <span className={`tabular-nums ${marcado ? 'text-white/70' : 'text-grafite-suave/80'}`}>{opcao.contagem}</span>
            )}
          </button>
        )
      })}
    </div>
  )
}

/* ---------- Busca ---------- */

export function CampoBusca({
  valor,
  aoMudar,
  placeholder,
  rotulo,
  className = '',
}: {
  valor: string
  aoMudar: (valor: string) => void
  placeholder: string
  rotulo: string
  className?: string
}) {
  return (
    <div
      className={`flex min-h-11 items-center rounded-lg border border-linha-forte bg-white focus-within:border-marca focus-within:ring-3 focus-within:ring-marca/20 md:min-h-9 ${className}`}
    >
      <Search className="ml-2.5 size-4 shrink-0 text-grafite-suave" aria-hidden="true" />
      <input
        type="search"
        aria-label={rotulo}
        value={valor}
        onChange={(evento) => aoMudar(evento.target.value)}
        placeholder={placeholder}
        className="h-11 w-full min-w-0 bg-transparent px-2 text-[0.9375rem] outline-none placeholder:text-grafite-suave/70 md:h-9 [&::-webkit-search-cancel-button]:hidden"
      />
      {valor && (
        <button
          type="button"
          onClick={() => aoMudar('')}
          aria-label="Limpar busca"
          className="mr-1 flex size-7 items-center justify-center rounded-md text-grafite-suave hover:bg-fundo hover:text-grafite"
        >
          <X className="size-4" aria-hidden="true" />
        </button>
      )}
    </div>
  )
}

/* ---------- Estados de tela ---------- */

export function Carregando({ texto = 'Carregando…' }: { texto?: string }) {
  return (
    <div className="flex items-center justify-center gap-2 py-12 text-grafite-suave" role="status">
      <LoaderCircle className="size-5 animate-spin" aria-hidden="true" />
      {texto}
    </div>
  )
}

export function Aviso({ tom = 'erro', children }: { tom?: 'erro' | 'atencao' | 'sucesso'; children: ReactNode }) {
  const estilos = {
    erro: 'border-perigo/30 bg-perigo-clara text-perigo',
    atencao: 'border-alerta-borda bg-alerta-clara text-grafite',
    sucesso: 'border-sucesso/30 bg-sucesso-clara text-sucesso',
  }
  return (
    <div role={tom === 'erro' ? 'alert' : 'status'} className={`rounded-lg border px-4 py-3 text-sm ${estilos[tom]}`}>
      {children}
    </div>
  )
}

export function Vazio({ titulo, texto, acao }: { titulo: string; texto: string; acao?: ReactNode }) {
  return (
    <div className="rounded-lg border border-dashed border-linha-forte bg-white/60 px-5 py-10 text-center">
      <p className="text-lg font-bold [font-stretch:112.5%]">{titulo}</p>
      <p className="mx-auto mt-1 max-w-sm text-grafite-suave">{texto}</p>
      {acao && <div className="mt-5">{acao}</div>}
    </div>
  )
}

export function Superficie({ children, className = '' }: { children: ReactNode; className?: string }) {
  return <section className={`rounded-lg border border-linha bg-white ${className}`}>{children}</section>
}

/** Valor em reais colorido: verde se positivo, vermelho se negativo. */
export function ValorComSinal({ valor, children }: { valor: number; children: ReactNode }) {
  const cor = valor < 0 ? 'text-perigo' : valor > 0 ? 'text-sucesso' : 'text-grafite'
  return <span className={`font-bold ${cor}`}>{children}</span>
}

/* ---------- Selo (situação, status) ---------- */

export type TomSelo = 'neutro' | 'marca' | 'alerta' | 'sucesso' | 'perigo'

const ESTILOS_SELO: Record<TomSelo, string> = {
  neutro: 'bg-white text-grafite-suave ring-1 ring-inset ring-linha-forte',
  marca: 'bg-marca-clara text-marca-texto ring-1 ring-inset ring-marca/30',
  alerta: 'bg-alerta-clara text-alerta ring-1 ring-inset ring-alerta-borda',
  sucesso: 'bg-sucesso-clara text-sucesso ring-1 ring-inset ring-sucesso/25',
  perigo: 'bg-perigo-clara text-perigo ring-1 ring-inset ring-perigo/25',
}

export function Selo({ tom = 'neutro', children }: { tom?: TomSelo; children: ReactNode }) {
  return (
    <span className={`inline-flex items-center whitespace-nowrap rounded-md px-1.5 py-px text-xs font-semibold ${ESTILOS_SELO[tom]}`}>
      {children}
    </span>
  )
}

/* ---------- Cabeçalho de página ---------- */

export function CabecalhoDePagina({ titulo, descricao, acoes }: { titulo: string; descricao?: ReactNode; acoes?: ReactNode }) {
  return (
    <div className="flex flex-wrap items-end justify-between gap-3">
      <div className="min-w-0">
        <h1 className="text-2xl font-bold leading-tight tracking-tight">{titulo}</h1>
        {descricao && <p className="mt-1 text-sm text-grafite-suave">{descricao}</p>}
      </div>
      {acoes && <div className="flex flex-wrap gap-2">{acoes}</div>}
    </div>
  )
}
