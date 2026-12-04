/** Estilos dos botões, compartilhados pelo componente Botao e por links que parecem botão. */

export type VarianteBotao = 'primario' | 'escuro' | 'secundario' | 'perigo' | 'discreto'

const ESTILOS_BOTAO: Record<VarianteBotao, string> = {
  primario:
    'bg-marca text-grafite-profundo shadow-[inset_0_-1px_0_rgb(0_0_0/0.18)] hover:bg-marca-forte disabled:bg-marca/45 disabled:text-grafite-profundo/60 disabled:shadow-none',
  escuro: 'bg-grafite text-white hover:bg-grafite-profundo disabled:bg-grafite/40',
  secundario:
    'border border-linha-forte bg-white text-grafite hover:border-grafite hover:bg-fundo disabled:border-linha disabled:text-grafite/45',
  perigo: 'border border-perigo/35 bg-white text-perigo hover:border-perigo hover:bg-perigo-clara',
  discreto: 'text-grafite-suave hover:bg-grafite/5 hover:text-grafite',
}

/** 44 px no celular (alvo de toque), 36 px no computador, como os controles de um sistema de escritório. */
const BASE_BOTAO =
  'inline-flex min-h-11 items-center justify-center gap-2 whitespace-nowrap rounded-lg px-4 text-sm font-semibold transition-[background-color,border-color,color] duration-150 active:translate-y-px disabled:cursor-not-allowed disabled:active:translate-y-0 md:min-h-9'

/** Classes do botão, para usar também em links que parecem botão. */
export const estiloBotao = (variante: VarianteBotao = 'primario', extra = '') => `${BASE_BOTAO} ${ESTILOS_BOTAO[variante]} ${extra}`
