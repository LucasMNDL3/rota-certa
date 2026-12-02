import type { ReactNode } from 'react'
import { BombaDisplay } from '../../components/BombaDisplay'
import { Logo } from '../../components/Logo'

/**
 * Moldura das telas de entrar e criar conta. Ao lado do formulário, um exemplo real
 * do cálculo explica o produto em um olhar (RN07: 7,4 km de moto a 38 km/l, gasolina a R$ 6,29).
 */
export function TelaDeAcesso({ titulo, subtitulo, children }: { titulo: string; subtitulo: string; children: ReactNode }) {
  return (
    <div className="min-h-dvh px-4 py-8 sm:py-12">
      <div className="mx-auto grid max-w-5xl items-start gap-10 md:grid-cols-[1fr_1fr] md:gap-16">
        <main>
          <Logo tamanho="grande" />
          <h1 className="mt-10 text-4xl font-extrabold tracking-tight">{titulo}</h1>
          <p className="mt-2 max-w-md text-lg text-asfalto-suave">{subtitulo}</p>
          <div className="mt-8 max-w-md">{children}</div>
        </main>

        <aside className="md:pt-24" aria-labelledby="titulo-exemplo">
          <h2 id="titulo-exemplo" className="text-lg font-bold">
            Quanto custou aquela entrega?
          </h2>
          <p className="mt-1 max-w-md text-asfalto-suave">
            Você informa saída e entrega. O RotaCerta busca a distância no mapa e usa o consumo do seu veículo para
            mostrar o gasto de combustível de cada corrida.
          </p>
          <div className="mt-5 max-w-md">
            <BombaDisplay
              legenda="Exemplo: moto que faz 38 km/l, gasolina a R$ 6,29"
              destaque={{ rotulo: 'Total a pagar', unidade: 'R$', valor: 1.22, casas: 2, inteiros: 3, acessivel: 'R$ 1,22' }}
              leituras={[
                { rotulo: 'Distância', unidade: 'km', valor: 7.4, casas: 2, inteiros: 3, acessivel: '7,4 km' },
                { rotulo: 'Litros', unidade: 'L', valor: 0.195, casas: 3, inteiros: 2, acessivel: '0,195 litro' },
                { rotulo: 'Preço do litro', unidade: 'R$', valor: 6.29, casas: 3, inteiros: 2, acessivel: 'R$ 6,290' },
              ]}
            />
          </div>
        </aside>
      </div>
    </div>
  )
}
