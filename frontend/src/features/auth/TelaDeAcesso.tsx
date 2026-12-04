import type { ReactNode } from 'react'
import { BombaDisplay } from '../../components/BombaDisplay'
import { Logo } from '../../components/Logo'

/**
 * Moldura da tela de entrada. Ao lado do formulário, um exemplo real do cálculo explica o produto
 * em um olhar: van a diesel que faz 9 km/l, 112 km ida e volta, diesel a R$ 6,10.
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
            Uma agenda que não deixa marcar errado
          </h2>
          <p className="mt-1 max-w-md text-asfalto-suave">
            Você marca saída, destinos e horários. O RotaCerta confere se o veículo, o motorista e os passageiros
            estão livres, calcula a distância no mapa e mostra o custo de cada viagem.
          </p>
          <div className="mt-5 max-w-md">
            <BombaDisplay
              legenda="Exemplo: van que faz 9 km/l, Goiânia–Anápolis ida e volta, diesel a R$ 6,10"
              destaque={{ rotulo: 'Combustível', unidade: 'R$', valor: 75.91, casas: 2, inteiros: 3, acessivel: 'R$ 75,91' }}
              leituras={[
                { rotulo: 'Distância', unidade: 'km', valor: 112, casas: 1, inteiros: 4, acessivel: '112 km' },
                { rotulo: 'Litros', unidade: 'L', valor: 12.444, casas: 3, inteiros: 2, acessivel: '12,444 litros' },
                { rotulo: 'Preço do diesel', unidade: 'R$', valor: 6.1, casas: 3, inteiros: 2, acessivel: 'R$ 6,100' },
              ]}
            />
          </div>
        </aside>
      </div>
    </div>
  )
}
