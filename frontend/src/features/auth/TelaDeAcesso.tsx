import type { ReactNode } from 'react'
import { BombaDisplay } from '../../components/BombaDisplay'
import { Logo } from '../../components/Logo'

/**
 * Moldura da tela de entrada. Ao lado do formulário, um exemplo real do cálculo explica o produto
 * em um olhar: van a diesel que faz 9 km/l, 112 km ida e volta, diesel a R$ 6,10.
 */
export function TelaDeAcesso({ titulo, subtitulo, children }: { titulo: string; subtitulo: string; children: ReactNode }) {
  return (
    <div className="grid min-h-dvh bg-white lg:grid-cols-[minmax(0,1fr)_minmax(0,1.05fr)]">
      <main className="flex flex-col px-6 py-8 sm:px-12 sm:py-12 lg:px-16">
        <Logo tamanho="grande" />
        <div className="my-auto w-full max-w-md py-12">
          <h1 className="text-4xl font-bold tracking-tight">{titulo}</h1>
          <p className="mt-3 text-lg text-grafite-suave">{subtitulo}</p>
          <div className="mt-9">{children}</div>
        </div>
      </main>

      <aside
        className="flex flex-col justify-center bg-grafite-profundo px-6 py-12 text-white sm:px-12 lg:px-16"
        aria-labelledby="titulo-exemplo"
      >
        <div className="w-full max-w-lg">
          <h2 id="titulo-exemplo" className="text-[1.75rem] font-bold leading-tight tracking-tight sm:text-3xl">
            Uma agenda que não deixa marcar errado
          </h2>
          <p className="mt-4 text-white/65">
            Você marca saída, destinos e horários. O RotaCerta confere se o veículo, o motorista e os passageiros
            estão livres, calcula a distância no mapa e mostra o custo de cada viagem.
          </p>
          <div className="mt-9">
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
        </div>
      </aside>
    </div>
  )
}
