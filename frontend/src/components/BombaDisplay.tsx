import { digitosLcd } from '../lib/lcd'

/**
 * Visor de custos no estilo do computador de bordo: tela escura com dígitos laranja de 7 segmentos.
 * Mostra exatamente o que o sistema calcula: quilômetros viram litros, e litros viram custo.
 */

export interface LeituraBomba {
  rotulo: string
  valor: number
  casas: number
  /** Quantidade mínima de dígitos inteiros; os que sobram aparecem apagados, como na bomba real */
  inteiros?: number
  unidade?: string
  /** Texto lido por leitores de tela no lugar dos dígitos */
  acessivel: string
}

interface Props {
  destaque: LeituraBomba
  leituras: LeituraBomba[]
  legenda?: string
}

function Digitos({ leitura, tamanho }: { leitura: LeituraBomba; tamanho: 'grande' | 'normal' }) {
  const { aceso, apagado } = digitosLcd(leitura.valor, leitura.casas, leitura.inteiros)
  const fonte = tamanho === 'grande' ? 'text-[2.15rem] sm:text-[2.6rem]' : 'text-[1.15rem] sm:text-xl'
  return (
    <span className={`relative inline-block font-lcd leading-none ${fonte}`} aria-hidden="true">
      <span className="absolute inset-0 text-right text-visor-digito/[0.1]">{apagado}</span>
      <span className="relative text-visor-digito [text-shadow:0_0_14px_rgb(255_122_46/0.35)]">{aceso}</span>
    </span>
  )
}

export function BombaDisplay({ destaque, leituras, legenda }: Props) {
  return (
    <figure className="rounded-2xl bg-grafite p-2 ring-1 ring-black/40 sm:p-2.5">
      <div
        className="rounded-xl bg-visor px-4 pb-3 pt-3.5 shadow-[inset_0_2px_10px_rgb(0_0_0/0.6)] ring-1 ring-inset ring-white/5"
        role="group"
        aria-label={legenda ?? 'Visor de cálculo'}
      >
        <div className="flex items-end justify-between gap-3 border-b border-white/10 pb-3">
          <span className="text-sm font-semibold text-white/75">{destaque.rotulo}</span>
          <span className="flex items-baseline gap-1.5">
            {destaque.unidade && (
              <span className="text-base font-bold text-visor-digito/80" aria-hidden="true">
                {destaque.unidade}
              </span>
            )}
            <Digitos leitura={destaque} tamanho="grande" />
            <span className="sr-only">{destaque.acessivel}</span>
          </span>
        </div>

        <dl className="mt-2.5 grid grid-cols-1 gap-y-2">
          {leituras.map((leitura) => (
            <div key={leitura.rotulo} className="flex items-center justify-between gap-3">
              <dt className="text-sm text-white/60">{leitura.rotulo}</dt>
              <dd className="flex items-baseline gap-1.5">
                <Digitos leitura={leitura} tamanho="normal" />
                {leitura.unidade && (
                  <span className="w-6 text-xs font-semibold text-white/50" aria-hidden="true">
                    {leitura.unidade}
                  </span>
                )}
                <span className="sr-only">{leitura.acessivel}</span>
              </dd>
            </div>
          ))}
        </dl>
      </div>
      {legenda && <figcaption className="px-2 pb-0.5 pt-2 text-xs text-white/60">{legenda}</figcaption>}
    </figure>
  )
}
