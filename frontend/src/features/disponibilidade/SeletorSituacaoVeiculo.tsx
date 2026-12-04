import { useState } from 'react'
import { CelulaSelecao } from '../../components/CelulaSelecao'
import { dataEHora, paraInstante } from '../../lib/datas'
import type { MotivoIndisponibilidade, Veiculo } from '../../types/api'

const NOMES: Record<'AGENDA' | MotivoIndisponibilidade, string> = {
  AGENDA: 'Pela agenda',
  EM_USO: 'Em uso fora da agenda',
  MANUTENCAO: 'Em manutenção',
}

/**
 * Situação marcada à mão: "Pela agenda" (o normal: em uso só quando há viagem), "Em uso fora da agenda"
 * ou "Em manutenção". Marcado, aparece o campo da previsão de volta, opcional.
 */
export function SeletorSituacaoVeiculo({
  veiculo,
  salvando,
  aoMudar,
}: {
  veiculo: Veiculo
  salvando: boolean
  aoMudar: (motivo: MotivoIndisponibilidade | null, previsao: string | null) => void
}) {
  const marcada = veiculo.indisponibilidade
  const atual = marcada?.motivo ?? 'AGENDA'
  const previsaoAtual = marcada?.ate ? `${dataEHora(marcada.ate).data}T${dataEHora(marcada.ate).hora}` : ''
  const [previsao, setPrevisao] = useState(previsaoAtual)
  const [anterior, setAnterior] = useState(previsaoAtual)
  // O valor salvo mudou (outra tela, ou a gravação terminou): o campo acompanha
  if (anterior !== previsaoAtual) {
    setAnterior(previsaoAtual)
    setPrevisao(previsaoAtual)
  }

  const gravarPrevisao = () => {
    if (!marcada || previsao === previsaoAtual) return
    const [data, hora] = previsao.split('T')
    aoMudar(marcada.motivo, previsao ? paraInstante(data, hora) : null)
  }

  return (
    <div className="flex flex-wrap items-center gap-1">
      <CelulaSelecao
        rotulo={`Situação do ${veiculo.prefixo} marcada à mão`}
        valor={atual}
        salvando={salvando}
        className="w-44"
        opcoes={(['AGENDA', 'EM_USO', 'MANUTENCAO'] as const).map((valor) => ({ valor, texto: NOMES[valor] }))}
        aoMudar={(valor) => aoMudar(valor === 'AGENDA' ? null : (valor as MotivoIndisponibilidade), null)}
        exibicao={
          <span className={atual === 'AGENDA' ? 'text-grafite-suave' : 'font-semibold'}>{NOMES[atual]}</span>
        }
      />
      {marcada && (
        <label className="flex items-center gap-1 text-xs text-grafite-suave">
          Volta
          <input
            type="datetime-local"
            value={previsao}
            onChange={(evento) => setPrevisao(evento.target.value)}
            onBlur={gravarPrevisao}
            onKeyDown={(evento) => evento.key === 'Enter' && gravarPrevisao()}
            aria-label={`Previsão de volta do ${veiculo.prefixo}`}
            className="h-8 rounded-md border border-linha-forte bg-white px-1.5 text-xs text-grafite outline-none focus:border-marca focus:ring-2 focus:ring-marca/25"
          />
        </label>
      )}
    </div>
  )
}
