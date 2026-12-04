import { BombaDisplay } from '../../components/BombaDisplay'
import {
  NOMES_COMBUSTIVEL,
  NOMES_TIPO_VEICULO,
  formatarCustoPorKm,
  formatarDuracao,
  formatarKm,
  formatarLitros,
  formatarMoeda,
  formatarPrecoLitro,
} from '../../lib/formatar'
import type { Viagem } from '../../types/api'

/**
 * Recibo da viagem: o visor de bomba mostra o combustível (km → litros → reais)
 * e, abaixo, a conta completa com desgaste e despesas.
 */
export function ReciboViagem({ viagem, simulacao = false }: { viagem: Viagem; simulacao?: boolean }) {
  const { custos } = viagem
  const combustivel = NOMES_COMBUSTIVEL[viagem.combustivel].toLowerCase()
  const tipo = NOMES_TIPO_VEICULO[viagem.veiculo.tipo].toLowerCase()

  return (
    <div className="grid gap-4">
      <BombaDisplay
        legenda={
          viagem.modoDistancia === 'ROTA_CALCULADA'
            ? `Distância pelo mapa${viagem.retornaAOrigem ? ', com a volta' : ''}${viagem.duracaoMinutos ? `, cerca de ${formatarDuracao(viagem.duracaoMinutos)} ao volante` : ''}`
            : 'Distância informada à mão'
        }
        destaque={{
          rotulo: 'Combustível',
          unidade: 'R$',
          valor: custos.combustivel,
          casas: 2,
          inteiros: 3,
          acessivel: formatarMoeda(custos.combustivel),
        }}
        leituras={[
          { rotulo: 'Distância', unidade: 'km', valor: viagem.distanciaKm, casas: 1, inteiros: 4, acessivel: formatarKm(viagem.distanciaKm) },
          { rotulo: 'Litros', unidade: 'L', valor: viagem.litros, casas: 3, inteiros: 3, acessivel: formatarLitros(viagem.litros) },
          {
            rotulo: `Preço do ${combustivel}`,
            unidade: 'R$',
            valor: viagem.precoLitro,
            casas: 3,
            inteiros: 2,
            acessivel: formatarPrecoLitro(viagem.precoLitro),
          },
        ]}
      />

      <dl className="grid gap-2 rounded-xl border border-linha bg-white p-4">
        <div className="flex justify-between gap-3">
          <dt className="text-grafite-suave">
            Combustível
            <span className="block text-xs">
              {viagem.consumoKmPorLitro.toLocaleString('pt-BR')} km/l no {combustivel}
            </span>
          </dt>
          <dd className="font-semibold">{formatarMoeda(custos.combustivel)}</dd>
        </div>
        <div className="flex justify-between gap-3">
          <dt className="text-grafite-suave">
            Desgaste do veículo
            <span className="block text-xs">
              média de {tipo}: {formatarCustoPorKm(viagem.custoDesgasteKm)} × {formatarKm(viagem.distanciaKm)}
            </span>
          </dt>
          <dd className="font-semibold">{formatarMoeda(custos.desgaste)}</dd>
        </div>
        {!simulacao && (
          <div className="flex justify-between gap-3">
            <dt className="text-grafite-suave">Despesas</dt>
            <dd className="font-semibold">{formatarMoeda(custos.despesas)}</dd>
          </div>
        )}
        <div className="mt-1 flex items-baseline justify-between gap-3 border-t-2 border-grafite pt-2">
          <dt className="font-bold">{simulacao ? 'Custo estimado' : 'Custo da viagem'}</dt>
          <dd className="text-2xl font-bold [font-stretch:112.5%]">{formatarMoeda(custos.total)}</dd>
        </div>
        <div className="flex justify-between gap-3 text-sm text-grafite-suave">
          <dt>Por km</dt>
          <dd>{formatarMoeda(custos.custoPorKm)}</dd>
        </div>
        {custos.custoPorPassageiro !== null && (
          <div className="flex justify-between gap-3 text-sm text-grafite-suave">
            <dt>Por passageiro</dt>
            <dd>{formatarMoeda(custos.custoPorPassageiro)}</dd>
          </div>
        )}
      </dl>
    </div>
  )
}
