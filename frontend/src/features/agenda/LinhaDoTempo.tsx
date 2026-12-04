import { Link, useNavigate } from 'react-router'
import { diasDaSemana, hojeIso } from '../../lib/datas'
import { NOMES_AFASTAMENTO, descreverDestinos, formatarDataCurta, formatarHora, formatarPeriodo } from '../../lib/formatar'
import type { Afastamento, Viagem } from '../../types/api'
import { diaClicado, intervaloDoAfastamento, posicaoNaSemana } from './posicao'

export interface LinhaDaAgenda {
  id: string
  titulo: string
  detalhe?: string
}

interface Props {
  segunda: string
  linhas: LinhaDaAgenda[]
  agruparPor: 'veiculo' | 'motorista'
  viagens: Viagem[]
  afastamentos: Afastamento[]
  agora?: Date
}

const ESTILO_SITUACAO = {
  AGENDADA: 'bg-placa text-white',
  EM_ANDAMENTO: 'bg-placa-escura text-white outline outline-3 outline-offset-1 outline-faixa',
  CONCLUIDA: 'bg-placa/55 text-white',
  CANCELADA: 'hidden',
} as const

/**
 * Semana da frota numa linha do tempo: uma faixa por veículo (ou motorista), as viagens como placas verdes
 * e os afastamentos com as listras de obra. As regras de choque garantem que nada se sobrepõe numa faixa.
 * Clicar num espaço vazio abre uma nova viagem naquele dia, já com o veículo ou o motorista escolhido.
 */
export function LinhaDoTempo({ segunda, linhas, agruparPor, viagens, afastamentos, agora = new Date() }: Props) {
  const navigate = useNavigate()
  const dias = diasDaSemana(segunda)
  const hoje = hojeIso(agora)
  const marcaAgora = posicaoNaSemana(agora.getTime(), agora.getTime() + 1, segunda)

  const viagensDa = (linhaId: string) =>
    viagens.filter((viagem) => (agruparPor === 'veiculo' ? viagem.veiculo.id : viagem.motorista.id) === linhaId)

  return (
    <div className="overflow-x-auto rounded-xl border border-linha bg-white">
      <div className="min-w-[60rem]">
        <div className="grid grid-cols-[11rem_1fr] border-b border-linha">
          <div className="px-3 py-2 text-sm font-semibold text-asfalto-suave">
            {agruparPor === 'veiculo' ? 'Veículo' : 'Motorista'}
          </div>
          <div className="grid grid-cols-7">
            {dias.map((dia) => (
              <div
                key={dia}
                className={`border-l border-linha px-2 py-2 text-sm font-bold ${dia === hoje ? 'bg-faixa-clara' : ''}`}
              >
                {formatarDataCurta(dia).replace(/ de \w+$/, '')}
              </div>
            ))}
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
                const dia = dias[diaClicado(evento.clientX - caixa.left, caixa.width)]
                const parametro = agruparPor === 'veiculo' ? 'veiculoId' : 'motoristaId'
                navigate(`/viagens/nova?data=${dia}&${parametro}=${linha.id}`)
              }}
              title="Clique num espaço livre para agendar"
            >
              <div className="pointer-events-none absolute inset-0 grid grid-cols-7" aria-hidden="true">
                {dias.map((dia) => (
                  <div key={dia} className={`border-l border-linha ${dia === hoje ? 'bg-faixa-clara/50' : ''}`} />
                ))}
              </div>

              {agruparPor === 'motorista' &&
                afastamentos
                  .filter((afastamento) => afastamento.motoristaId === linha.id)
                  .map((afastamento) => {
                    const { inicioMs, fimMs } = intervaloDoAfastamento(afastamento.inicio, afastamento.fim)
                    const posicao = posicaoNaSemana(inicioMs, fimMs, segunda)
                    if (!posicao) return null
                    return (
                      <div
                        key={afastamento.id}
                        className="faixa-de-obra absolute top-2 bottom-2 flex items-center rounded-md px-1.5"
                        style={{ left: `${posicao.esquerda}%`, width: `${posicao.largura}%` }}
                        title={`${NOMES_AFASTAMENTO[afastamento.tipo]}${afastamento.observacao ? `: ${afastamento.observacao}` : ''}`}
                      >
                        <span className="truncate rounded bg-white px-1.5 py-0.5 text-xs font-bold">
                          {NOMES_AFASTAMENTO[afastamento.tipo]}
                        </span>
                      </div>
                    )
                  })}

              {viagensDa(linha.id).map((viagem) => {
                const posicao = posicaoNaSemana(new Date(viagem.saida).getTime(), new Date(viagem.retorno).getTime(), segunda)
                if (!posicao || viagem.situacao === 'CANCELADA') return null
                const destinos = descreverDestinos(viagem.destinos)
                const quem = agruparPor === 'veiculo' ? viagem.motorista.nome : viagem.veiculo.prefixo
                return (
                  <Link
                    key={viagem.id}
                    to={`/viagens/${viagem.id}`}
                    className={`absolute top-2 bottom-2 flex min-w-1.5 flex-col justify-center overflow-hidden px-2 shadow-[inset_0_0_0_2px_rgba(255,255,255,0.85)] hover:brightness-110 focus-visible:z-10 ${
                      ESTILO_SITUACAO[viagem.situacao]
                    } ${posicao.continuaAntes ? 'rounded-l-none' : 'rounded-l-md'} ${posicao.continuaDepois ? 'rounded-r-none' : 'rounded-r-md'}`}
                    style={{ left: `${posicao.esquerda}%`, width: `${posicao.largura}%` }}
                    title={`${destinos}\n${formatarPeriodo(viagem.saida, viagem.retorno)}\n${viagem.veiculo.prefixo} com ${viagem.motorista.nome}, ${viagem.passageiros.length} passageiro(s)`}
                    aria-label={`Viagem para ${destinos}, ${formatarPeriodo(viagem.saida, viagem.retorno)}, ${quem}`}
                  >
                    <span className="truncate text-sm font-extrabold leading-tight">{destinos}</span>
                    <span className="truncate text-xs leading-tight text-white/85">
                      {formatarHora(viagem.saida)}, {quem}
                    </span>
                  </Link>
                )
              })}

              {marcaAgora && (
                <div
                  className="pointer-events-none absolute -top-px -bottom-px w-0.5 bg-faixa"
                  style={{ left: `${marcaAgora.esquerda}%` }}
                  aria-hidden="true"
                />
              )}
            </div>
          </div>
        ))}
      </div>
    </div>
  )
}
