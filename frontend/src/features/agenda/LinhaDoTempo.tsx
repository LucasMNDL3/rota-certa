import type { CSSProperties } from 'react'
import { Link } from 'react-router'
import { NOMES_AFASTAMENTO, descreverDestinos, formatarDiaMes, formatarHora, formatarPeriodo } from '../../lib/formatar'
import { dataEHora } from '../../lib/datas'
import type { Afastamento, Viagem } from '../../types/api'
import { ESTILO_VIAGEM } from './estiloDaViagem'
import { colunaClicada, distribuirNaSemana, intervaloDoAfastamento, posicaoNoIntervalo } from './posicao'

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
  /** Semana: blocos de dia inteiro. Dia: barras proporcionais às horas. */
  modo: 'semana' | 'dia'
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

const ALTURA_FAIXA_REM = 3.75
const ALTURA_BLOCO_REM = 3.4

function horarioDaViagem(viagem: Viagem) {
  const saida = dataEHora(viagem.saida)
  const retorno = dataEHora(viagem.retorno)
  if (saida.data === retorno.data) return `${saida.hora}–${retorno.hora}`
  return `${saida.hora} até ${formatarDiaMes(retorno.data)}`
}

/**
 * A frota numa linha do tempo, uma linha por veículo (ou motorista).
 * Na semana, cada viagem ocupa o dia inteiro com hora, destino e quem vai escritos; viagens do mesmo dia
 * ficam uma embaixo da outra. No dia, as barras seguem as horas. Afastamentos aparecem hachurados.
 */
export function LinhaDoTempo({
  modo,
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
  const grade = { gridTemplateColumns: `repeat(${colunas.length}, minmax(0, 1fr))` }
  const marcaAgora = modo === 'dia' ? posicaoNoIntervalo(agora.getTime(), agora.getTime() + 1, comecoMs, duracaoMs) : null
  const validas = viagens.filter((viagem) => viagem.situacao !== 'CANCELADA')
  const viagensDa = (linhaId: string) =>
    validas.filter((viagem) => (agruparPor === 'veiculo' ? viagem.veiculo.id : viagem.motorista.id) === linhaId)
  const afastamentosDa = (linhaId: string) =>
    agruparPor === 'motorista' ? afastamentos.filter((afastamento) => afastamento.motoristaId === linhaId) : []
  const quemVai = (viagem: Viagem) => (agruparPor === 'veiculo' ? viagem.motorista.nome : viagem.veiculo.prefixo)

  return (
    <div className="overflow-x-auto rounded-xl border border-linha bg-white shadow-[0_1px_2px_rgb(16_17_20/0.05)]">
      <div className="min-w-[62rem]">
        <div className="grid grid-cols-[12rem_1fr] border-b border-linha-forte bg-fundo/60">
          <div className="px-4 py-2.5 text-sm font-semibold text-grafite-suave">{agruparPor === 'veiculo' ? 'Veículo' : 'Motorista'}</div>
          <div className="grid" style={grade}>
            {colunas.map((coluna) =>
              coluna.aoClicar ? (
                <button
                  key={coluna.chave}
                  type="button"
                  onClick={coluna.aoClicar}
                  className={`border-l border-linha px-2.5 py-2.5 text-left text-sm font-semibold transition-colors hover:bg-white hover:text-marca-texto ${
                    coluna.destaque ? 'bg-marca-clara text-marca-texto' : 'text-grafite'
                  }`}
                >
                  {coluna.rotulo}
                </button>
              ) : (
                <div
                  key={coluna.chave}
                  className={`border-l border-linha px-1 py-2.5 text-xs font-semibold ${coluna.destaque ? 'bg-marca-clara text-marca-texto' : 'text-grafite-suave'}`}
                >
                  {coluna.rotulo}
                </div>
              ),
            )}
          </div>
        </div>

        {linhas.map((linha) => {
          const viagensDaLinha = viagensDa(linha.id)
          const afastamentosDaLinha = afastamentosDa(linha.id)
          const semana =
            modo === 'semana'
              ? distribuirNaSemana(
                  [
                    ...afastamentosDaLinha.map((afastamento) => ({ id: afastamento.id, ...intervaloDoAfastamento(afastamento.inicio, afastamento.fim) })),
                    ...viagensDaLinha.map((viagem) => ({
                      id: viagem.id,
                      inicioMs: new Date(viagem.saida).getTime(),
                      fimMs: new Date(viagem.retorno).getTime(),
                    })),
                  ],
                  comecoMs,
                )
              : null
          const alturaRem = semana ? semana.faixas * ALTURA_FAIXA_REM + 0.35 : 4.25

          return (
            <div key={linha.id} className="grid grid-cols-[12rem_1fr] border-b border-linha last:border-b-0">
              <div className="min-w-0 px-4 py-3">
                <p className="truncate font-bold tracking-tight [font-stretch:112.5%]">{linha.titulo}</p>
                {linha.detalhe && <p className="truncate text-xs text-grafite-suave">{linha.detalhe}</p>}
              </div>
              <div
                className="relative cursor-copy"
                style={{ height: `${alturaRem}rem` }}
                onClick={(evento) => {
                  if (evento.target !== evento.currentTarget) return
                  const caixa = evento.currentTarget.getBoundingClientRect()
                  aoClicarVazio(colunaClicada(evento.clientX - caixa.left, caixa.width, colunas.length), linha.id)
                }}
                title="Clique num espaço livre para agendar"
              >
                <div className="pointer-events-none absolute inset-0 grid" style={grade} aria-hidden="true">
                  {colunas.map((coluna) => (
                    <div key={coluna.chave} className={`border-l border-linha ${coluna.destaque ? 'bg-marca-clara/35' : ''}`} />
                  ))}
                </div>

                {marcaAgora && (
                  <div
                    className="pointer-events-none absolute -top-px -bottom-px w-0.5 bg-marca"
                    style={{ left: `${marcaAgora.esquerda}%` }}
                    aria-hidden="true"
                  />
                )}

                {semana
                  ? semana.blocos.map((bloco) => {
                      const lugar = {
                        left: `calc(${(bloco.primeiroDia / 7) * 100}% + 4px)`,
                        width: `calc(${((bloco.ultimoDia - bloco.primeiroDia + 1) / 7) * 100}% - 8px)`,
                        top: `${0.35 + bloco.faixa * ALTURA_FAIXA_REM}rem`,
                        height: `${ALTURA_BLOCO_REM}rem`,
                      }
                      const afastamento = afastamentosDaLinha.find((item) => item.id === bloco.id)
                      if (afastamento) {
                        return <BlocoDeAfastamento key={bloco.id} afastamento={afastamento} estilo={lugar} />
                      }
                      const viagem = viagensDaLinha.find((item) => item.id === bloco.id)!
                      const destinos = descreverDestinos(viagem.destinos)
                      const estilo = ESTILO_VIAGEM[viagem.situacao]
                      return (
                        <Link
                          key={bloco.id}
                          to={`/viagens/${viagem.id}`}
                          className={`absolute flex flex-col justify-center overflow-hidden px-2.5 transition-colors focus-visible:z-10 ${estilo.bloco} ${
                            bloco.continuaAntes ? 'rounded-l-sm' : 'rounded-l-md'
                          } ${bloco.continuaDepois ? 'rounded-r-sm' : 'rounded-r-md'}`}
                          style={lugar}
                          title={`${destinos}\n${formatarPeriodo(viagem.saida, viagem.retorno)}\n${viagem.veiculo.prefixo} com ${viagem.motorista.nome}, ${viagem.passageiros.length} passageiro(s)`}
                          aria-label={`Viagem para ${destinos}, ${formatarPeriodo(viagem.saida, viagem.retorno)}, ${quemVai(viagem)}`}
                        >
                          <span className={`truncate text-[0.7rem] font-semibold leading-tight ${estilo.texto2}`}>{horarioDaViagem(viagem)}</span>
                          <span className="truncate text-[0.82rem] font-bold leading-tight">{destinos}</span>
                          <span className={`truncate text-[0.7rem] leading-tight ${estilo.texto2}`}>{quemVai(viagem)}</span>
                        </Link>
                      )
                    })
                  : (
                    <>
                      {afastamentosDaLinha.map((afastamento) => {
                        const { inicioMs, fimMs } = intervaloDoAfastamento(afastamento.inicio, afastamento.fim)
                        const lugar = posicaoNoIntervalo(inicioMs, fimMs, comecoMs, duracaoMs)
                        if (!lugar) return null
                        return (
                          <BlocoDeAfastamento
                            key={afastamento.id}
                            afastamento={afastamento}
                            estilo={{ left: `${lugar.esquerda}%`, width: `${lugar.largura}%`, top: '0.5rem', bottom: '0.5rem' }}
                          />
                        )
                      })}
                      {viagensDaLinha.map((viagem) => {
                        const lugar = posicaoNoIntervalo(new Date(viagem.saida).getTime(), new Date(viagem.retorno).getTime(), comecoMs, duracaoMs)
                        if (!lugar) return null
                        const destinos = descreverDestinos(viagem.destinos)
                        const estilo = ESTILO_VIAGEM[viagem.situacao]
                        return (
                          <Link
                            key={viagem.id}
                            to={`/viagens/${viagem.id}`}
                            className={`absolute top-2 bottom-2 flex min-w-1.5 flex-col justify-center overflow-hidden px-2.5 shadow-[inset_0_0_0_1px_rgb(255_255_255/0.25)] transition-colors focus-visible:z-10 ${estilo.bloco} ${
                              lugar.continuaAntes ? 'rounded-l-none' : 'rounded-l-md'
                            } ${lugar.continuaDepois ? 'rounded-r-none' : 'rounded-r-md'}`}
                            style={{ left: `${lugar.esquerda}%`, width: `${lugar.largura}%` }}
                            title={`${destinos}\n${formatarPeriodo(viagem.saida, viagem.retorno)}\n${viagem.veiculo.prefixo} com ${viagem.motorista.nome}, ${viagem.passageiros.length} passageiro(s)`}
                            aria-label={`Viagem para ${destinos}, ${formatarPeriodo(viagem.saida, viagem.retorno)}, ${quemVai(viagem)}`}
                          >
                            <span className="truncate text-sm font-bold leading-tight">{destinos}</span>
                            <span className={`truncate text-xs leading-tight ${estilo.texto2}`}>
                              {formatarHora(viagem.saida)} às {formatarHora(viagem.retorno)}, {quemVai(viagem)}
                            </span>
                          </Link>
                        )
                      })}
                    </>
                  )}
              </div>
            </div>
          )
        })}
      </div>
    </div>
  )
}

function BlocoDeAfastamento({ afastamento, estilo }: { afastamento: Afastamento; estilo: CSSProperties }) {
  const nome = NOMES_AFASTAMENTO[afastamento.tipo]
  const periodo =
    afastamento.inicio === afastamento.fim ? formatarDiaMes(afastamento.inicio) : `até ${formatarDiaMes(afastamento.fim)}`
  return (
    <div
      className="hachura absolute flex items-center rounded-md px-2 ring-1 ring-inset ring-linha-forte"
      style={estilo}
      title={`${nome}${afastamento.observacao ? `: ${afastamento.observacao}` : ''}`}
    >
      <span className="truncate rounded bg-white px-1.5 py-0.5 text-xs font-semibold text-grafite shadow-[0_0_0_1px_var(--color-linha-forte)]">
        {nome}, {periodo}
      </span>
    </div>
  )
}
