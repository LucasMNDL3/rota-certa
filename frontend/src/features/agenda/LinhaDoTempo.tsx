import { Link } from 'react-router'
import { NOMES_AFASTAMENTO, descreverDestinos, formatarHora, formatarPeriodo } from '../../lib/formatar'
import type { Afastamento, Viagem } from '../../types/api'
import { colunaClicada, intervaloDoAfastamento, posicaoNoIntervalo } from './posicao'

export interface LinhaDaAgenda {
  id: string
  titulo: string
  detalhe?: string
}

export interface ColunaDaAgenda {
  chave: string
  rotulo: string
  destaque?: boolean
  /** Clicar no cabeçalho da coluna (ex.: abrir o dia) */
  aoClicar?: () => void
}

interface Props {
  colunas: ColunaDaAgenda[]
  /** Início da janela, em ms */
  comecoMs: number
  /** Tamanho da janela, em ms */
  duracaoMs: number
  linhas: LinhaDaAgenda[]
  agruparPor: 'veiculo' | 'motorista'
  viagens: Viagem[]
  afastamentos: Afastamento[]
  /** Clique num espaço livre: índice da coluna e a linha */
  aoClicarVazio: (coluna: number, linhaId: string) => void
  agora?: Date
}

const ESTILO_SITUACAO = {
  AGENDADA: 'bg-placa text-white',
  EM_ANDAMENTO: 'bg-placa-escura text-white outline outline-3 outline-offset-1 outline-faixa',
  CONCLUIDA: 'bg-placa/55 text-white',
  CANCELADA: 'hidden',
} as const

/**
 * A frota numa linha do tempo: uma faixa por veículo (ou motorista), as viagens como placas verdes
 * e os afastamentos com as listras de obra. As regras de choque garantem que nada se sobrepõe numa faixa.
 * Serve tanto para a semana (7 colunas de dia) quanto para um dia (24 colunas de hora).
 */
export function LinhaDoTempo({
  colunas,
  comecoMs,
  duracaoMs,
  linhas,
  agruparPor,
  viagens,
  afastamentos,
  aoClicarVazio,
  agora = new Date(),
}: Props) {
  const posicao = (inicioMs: number, fimMs: number) => posicaoNoIntervalo(inicioMs, fimMs, comecoMs, duracaoMs)
  const marcaAgora = posicao(agora.getTime(), agora.getTime() + 1)
  const viagensDa = (linhaId: string) =>
    viagens.filter((viagem) => (agruparPor === 'veiculo' ? viagem.veiculo.id : viagem.motorista.id) === linhaId)
  const grade = { gridTemplateColumns: `repeat(${colunas.length}, minmax(0, 1fr))` }

  return (
    <div className="overflow-x-auto rounded-xl border border-linha bg-white">
      <div className="min-w-[60rem]">
        <div className="grid grid-cols-[11rem_1fr] border-b border-linha">
          <div className="px-3 py-2 text-sm font-semibold text-asfalto-suave">
            {agruparPor === 'veiculo' ? 'Veículo' : 'Motorista'}
          </div>
          <div className="grid" style={grade}>
            {colunas.map((coluna) =>
              coluna.aoClicar ? (
                <button
                  key={coluna.chave}
                  type="button"
                  onClick={coluna.aoClicar}
                  className={`border-l border-linha px-2 py-2 text-left text-sm font-bold hover:bg-concreto hover:underline ${
                    coluna.destaque ? 'bg-faixa-clara' : ''
                  }`}
                >
                  {coluna.rotulo}
                </button>
              ) : (
                <div
                  key={coluna.chave}
                  className={`border-l border-linha px-1 py-2 text-xs font-semibold text-asfalto-suave ${coluna.destaque ? 'bg-faixa-clara' : ''}`}
                >
                  {coluna.rotulo}
                </div>
              ),
            )}
          </div>
        </div>

        {linhas.map((linha) => (
          <div key={linha.id} className="grid grid-cols-[11rem_1fr] border-b border-linha last:border-b-0">
            <div className="min-w-0 px-3 py-2">
              <p className="truncate font-extrabold tracking-tight">{linha.titulo}</p>
              {linha.detalhe && <p className="truncate text-xs text-asfalto-suave">{linha.detalhe}</p>}
            </div>
            <div
              className="relative h-16 cursor-copy"
              onClick={(evento) => {
                if (evento.target !== evento.currentTarget) return
                const caixa = evento.currentTarget.getBoundingClientRect()
                aoClicarVazio(colunaClicada(evento.clientX - caixa.left, caixa.width, colunas.length), linha.id)
              }}
              title="Clique num espaço livre para agendar"
            >
              <div className="pointer-events-none absolute inset-0 grid" style={grade} aria-hidden="true">
                {colunas.map((coluna) => (
                  <div key={coluna.chave} className={`border-l border-linha ${coluna.destaque ? 'bg-faixa-clara/50' : ''}`} />
                ))}
              </div>

              {marcaAgora && (
                <div
                  className="pointer-events-none absolute -top-px -bottom-px w-0.5 bg-faixa"
                  style={{ left: `${marcaAgora.esquerda}%` }}
                  aria-hidden="true"
                />
              )}

              {agruparPor === 'motorista' &&
                afastamentos
                  .filter((afastamento) => afastamento.motoristaId === linha.id)
                  .map((afastamento) => {
                    const { inicioMs, fimMs } = intervaloDoAfastamento(afastamento.inicio, afastamento.fim)
                    const lugar = posicao(inicioMs, fimMs)
                    if (!lugar) return null
                    return (
                      <div
                        key={afastamento.id}
                        className="faixa-de-obra absolute top-2 bottom-2 flex items-center rounded-md px-1.5"
                        style={{ left: `${lugar.esquerda}%`, width: `${lugar.largura}%` }}
                        title={`${NOMES_AFASTAMENTO[afastamento.tipo]}${afastamento.observacao ? `: ${afastamento.observacao}` : ''}`}
                      >
                        <span className="truncate rounded bg-white px-1.5 py-0.5 text-xs font-bold">
                          {NOMES_AFASTAMENTO[afastamento.tipo]}
                        </span>
                      </div>
                    )
                  })}

              {viagensDa(linha.id).map((viagem) => {
                const lugar = posicao(new Date(viagem.saida).getTime(), new Date(viagem.retorno).getTime())
                if (!lugar || viagem.situacao === 'CANCELADA') return null
                const destinos = descreverDestinos(viagem.destinos)
                const quem = agruparPor === 'veiculo' ? viagem.motorista.nome : viagem.veiculo.prefixo
                const periodo = formatarPeriodo(viagem.saida, viagem.retorno)
                return (
                  <Link
                    key={viagem.id}
                    to={`/viagens/${viagem.id}`}
                    className={`absolute top-2 bottom-2 flex min-w-1.5 flex-col justify-center overflow-hidden px-2 shadow-[inset_0_0_0_2px_rgba(255,255,255,0.85)] hover:brightness-110 focus-visible:z-10 ${
                      ESTILO_SITUACAO[viagem.situacao]
                    } ${lugar.continuaAntes ? 'rounded-l-none' : 'rounded-l-md'} ${lugar.continuaDepois ? 'rounded-r-none' : 'rounded-r-md'}`}
                    style={{ left: `${lugar.esquerda}%`, width: `${lugar.largura}%` }}
                    title={`${destinos}\n${periodo}\n${viagem.veiculo.prefixo} com ${viagem.motorista.nome}, ${viagem.passageiros.length} passageiro(s)`}
                    aria-label={`Viagem para ${destinos}, ${periodo}, ${quem}`}
                  >
                    <span className="truncate text-sm font-extrabold leading-tight">{destinos}</span>
                    <span className="truncate text-xs leading-tight text-white/85">
                      {formatarHora(viagem.saida)} às {formatarHora(viagem.retorno)}, {quem}
                    </span>
                  </Link>
                )
              })}

            </div>
          </div>
        ))}
      </div>
    </div>
  )
}
