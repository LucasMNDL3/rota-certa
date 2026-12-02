import { digitosLcd } from '../lib/lcd'

/**
 * Visor de bomba de combustível: LCD esverdeado com dígitos de 7 segmentos.
 * É o elemento de identidade do app, porque mostra exatamente o que o sistema calcula:
 * quilômetros viram litros, e litros viram "total a pagar".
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
      <span className="absolute inset-0 text-right text-lcd-tinta/[0.09]">{apagado}</span>
      <span className="relative text-lcd-tinta">{aceso}</span>
    </span>
  )
}

export function BombaDisplay({ destaque, leituras, legenda }: Props) {
  return (
    <figure className="rounded-[20px] bg-asfalto p-2.5 sm:p-3">
      <div
        className="rounded-xl bg-lcd px-4 pb-3 pt-3.5 shadow-[inset_0_2px_6px_rgba(30,42,26,0.35)]"
        role="group"
        aria-label={legenda ?? 'Visor de cálculo'}
      >
        <div className="flex items-end justify-between gap-3 border-b border-lcd-tinta/20 pb-3">
          <span className="text-sm font-semibold text-lcd-tinta/80">{destaque.rotulo}</span>
          <span className="flex items-baseline gap-1.5">
            {destaque.unidade && (
              <span className="text-base font-bold text-lcd-tinta/80" aria-hidden="true">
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
              <dt className="text-sm text-lcd-tinta/75">{leitura.rotulo}</dt>
              <dd className="flex items-baseline gap-1.5">
                <Digitos leitura={leitura} tamanho="normal" />
                {leitura.unidade && (
                  <span className="w-6 text-xs font-semibold text-lcd-tinta/70" aria-hidden="true">
                    {leitura.unidade}
                  </span>
                )}
                <span className="sr-only">{leitura.acessivel}</span>
              </dd>
            </div>
          ))}
        </dl>
      </div>
      {legenda && <figcaption className="px-2 pb-0.5 pt-2 text-xs text-white/70">{legenda}</figcaption>}
    </figure>
  )
}
