import { CelulaSelecao } from '../../components/CelulaSelecao'
import type { Motorista, Veiculo } from '../../types/api'

/**
 * Veículo que o motorista costuma usar. Não é fixo: só vem sugerido ao agendar.
 * Sem preferência, a sugestão é o veículo que ele mais usou nos últimos 90 dias.
 */
export function SeletorVeiculoPreferido({
  motorista,
  veiculos,
  salvando,
  aoMudar,
}: {
  motorista: Motorista
  veiculos: Veiculo[]
  salvando: boolean
  aoMudar: (veiculoId: string | null) => void
}) {
  const preferido = veiculos.find((veiculo) => veiculo.id === motorista.veiculoPreferidoId)
  const maisUsado = veiculos.find((veiculo) => veiculo.id === motorista.veiculoMaisUsadoId)
  const ativos = veiculos.filter((veiculo) => veiculo.ativo)

  return (
    <CelulaSelecao
      rotulo={`Veículo preferido de ${motorista.nome}`}
      valor={motorista.veiculoPreferidoId ?? ''}
      salvando={salvando}
      className="w-48"
      opcoes={[
        { valor: '', texto: maisUsado ? `Sem preferência (usa mais o ${maisUsado.prefixo})` : 'Sem preferência' },
        ...ativos.map((veiculo) => ({
          valor: veiculo.id,
          texto: `${veiculo.prefixo} ${veiculo.modelo ?? ''}`.trim(),
        })),
      ]}
      aoMudar={(valor) => aoMudar(valor || null)}
      exibicao={
        preferido ? (
          <>
            <span className="font-bold">{preferido.prefixo}</span>{' '}
            <span className="text-grafite-suave">{preferido.modelo}</span>
          </>
        ) : maisUsado ? (
          <span className="text-grafite-suave">Usa mais o {maisUsado.prefixo}</span>
        ) : (
          <span className="text-grafite-suave">Sem preferência</span>
        )
      }
    />
  )
}
