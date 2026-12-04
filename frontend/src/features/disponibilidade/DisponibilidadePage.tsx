import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { CalendarPlus, Plus } from 'lucide-react'
import { useEffect, useMemo, useState } from 'react'
import { Link } from 'react-router'
import { ErroApi, mensagemDeErro } from '../../api/cliente'
import { api, chaves } from '../../api/endpoints'
import { AvisoFlutuante } from '../../components/AvisoFlutuante'
import { estiloBotao } from '../../components/estiloBotao'
import { IndicadorDeSituacao, type TomSituacao } from '../../components/Situacao'
import { ColunaOrdenavel, LINHA, TD, TD_COMPACTA, TH, Tabela } from '../../components/tabela'
import { Aviso, CabecalhoDePagina, Campo, CampoBusca, Carregando, Segmentado } from '../../components/ui'
import { dataEHora, hojeIso, paraInstante } from '../../lib/datas'
import {
  situacaoDoMotorista,
  situacaoDoVeiculo,
  veiculoSugerido,
  type Intervalo,
  type SituacaoCalculada,
} from '../../lib/disponibilidade'
import { formatarDiaMes, formatarHora } from '../../lib/formatar'
import { ordenar, proximaOrdem, type Ordem } from '../../lib/ordenacao'
import { normalizarBusca } from '../../lib/texto'
import { useAvisoFlutuante } from '../../lib/useAvisoFlutuante'
import type { Motorista, Veiculo } from '../../types/api'
import { SeletorSituacaoVeiculo } from './SeletorSituacaoVeiculo'
import { SeletorVeiculoPreferido } from './SeletorVeiculoPreferido'

type Modo = 'agora' | 'horario'
type Mostrar = 'todos' | 'disponiveis'
type Coluna = 'nome' | 'situacao'

/** Ordem das situações quando a coluna é ordenada: quem está livre primeiro. */
const PESO: Record<TomSituacao, number> = {
  disponivel: 0,
  conferir: 1,
  ocupado: 2,
  manutencao: 3,
  afastado: 4,
  agendada: 5,
  andamento: 5,
  concluida: 5,
  cancelada: 5,
  inativo: 6,
}

/** Agora arredondado para os próximos 15 minutos, para sugerir a saída ao agendar. */
function proximoQuartoDeHora(agora: Date) {
  const passo = 15 * 60_000
  return dataEHora(new Date(Math.ceil(agora.getTime() / passo) * passo).toISOString())
}

function textoDoErro(erro: unknown) {
  if (erro instanceof ErroApi && erro.choques.length > 0) return erro.choques.map((choque) => choque.mensagem).join(' ')
  return mensagemDeErro(erro)
}

/**
 * A aba "Disponibilidade" da planilha: veículos e motoristas, cada um com a situação no horário escolhido
 * (agora, se nada for escolhido). Daqui se marca veículo em uso ou em manutenção, se escolhe o veículo
 * preferido do motorista e se agenda com o recurso já preenchido.
 */
export function DisponibilidadePage() {
  const queryClient = useQueryClient()
  const aviso = useAvisoFlutuante()
  const [modo, setModo] = useState<Modo>('agora')
  const [mostrar, setMostrar] = useState<Mostrar>('todos')
  const [busca, setBusca] = useState('')
  const [agora, setAgora] = useState(() => new Date())
  const hoje = hojeIso(agora)
  const [horario, setHorario] = useState({ dataSaida: hoje, horaSaida: '07:00', dataRetorno: hoje, horaRetorno: '18:00' })
  const [ordemVeiculos, setOrdemVeiculos] = useState<Ordem<Coluna>>({ coluna: 'nome', direcao: 'asc' })
  const [ordemMotoristas, setOrdemMotoristas] = useState<Ordem<Coluna>>({ coluna: 'nome', direcao: 'asc' })

  // No modo "agora", a situação acompanha o relógio
  useEffect(() => {
    if (modo !== 'agora') return
    const relogio = window.setInterval(() => setAgora(new Date()), 60_000)
    return () => window.clearInterval(relogio)
  }, [modo])

  const intervaloEscolhido: Intervalo | null = useMemo(() => {
    if (modo === 'agora') {
      return { saida: agora.toISOString(), retorno: new Date(agora.getTime() + 60_000).toISOString() }
    }
    const { dataSaida, horaSaida, dataRetorno, horaRetorno } = horario
    if (!dataSaida || !horaSaida || !dataRetorno || !horaRetorno) return null
    const saida = paraInstante(dataSaida, horaSaida)
    const retorno = paraInstante(dataRetorno, horaRetorno)
    return retorno > saida ? { saida, retorno } : null
  }, [modo, agora, horario])

  const de = intervaloEscolhido ? dataEHora(intervaloEscolhido.saida).data : hoje
  const ate = intervaloEscolhido ? dataEHora(intervaloEscolhido.retorno).data : hoje
  const filtroViagens = { de, ate }

  const veiculos = useQuery({ queryKey: chaves.veiculos(), queryFn: () => api.veiculos.listar() })
  const motoristas = useQuery({ queryKey: chaves.motoristas(), queryFn: () => api.motoristas.listar() })
  const viagens = useQuery({ queryKey: chaves.viagens(filtroViagens), queryFn: () => api.viagens.listar(filtroViagens) })
  const afastamentos = useQuery({
    queryKey: chaves.afastamentosNoPeriodo(de, ate),
    queryFn: () => api.afastamentos.noPeriodo(de, ate),
  })

  const alterarSituacao = useMutation({
    mutationFn: ({ veiculo, motivo, previsao }: { veiculo: Veiculo; motivo: 'EM_USO' | 'MANUTENCAO' | null; previsao: string | null }) =>
      api.veiculos.alterarSituacao(veiculo.id, motivo, previsao),
    onSuccess: async (salvo) => {
      await Promise.all([
        queryClient.invalidateQueries({ queryKey: chaves.todosVeiculos }),
        queryClient.invalidateQueries({ queryKey: ['disponibilidade'] }),
      ])
      const marcada = salvo.indisponibilidade
      aviso.sucesso(
        !marcada
          ? `${salvo.prefixo} volta a seguir a agenda.`
          : marcada.motivo === 'MANUTENCAO'
            ? `${salvo.prefixo} em manutenção${marcada.ate ? ` até ${formatarDiaMes(dataEHora(marcada.ate).data)} às ${formatarHora(marcada.ate)}` : ''}. Não entra em viagens até ser liberado.`
            : `${salvo.prefixo} marcado em uso. Não entra em viagens até ser liberado.`,
      )
    },
    onError: (erro) => aviso.erro(textoDoErro(erro)),
  })

  const definirPreferido = useMutation({
    mutationFn: ({ motorista, veiculoId }: { motorista: Motorista; veiculoId: string | null }) =>
      api.motoristas.definirVeiculoPreferido(motorista.id, veiculoId),
    onSuccess: async (salvo) => {
      await queryClient.invalidateQueries({ queryKey: chaves.todosMotoristas })
      const preferido = veiculos.data?.find((veiculo) => veiculo.id === salvo.veiculoPreferidoId)
      aviso.sucesso(
        preferido
          ? `${salvo.nome} prefere o ${preferido.prefixo}. Ele vem sugerido ao agendar.`
          : `${salvo.nome} ficou sem veículo preferido.`,
      )
    },
    onError: (erro) => aviso.erro(textoDoErro(erro)),
  })

  const termo = normalizarBusca(busca)
  const linhasVeiculos = useMemo(() => {
    if (!intervaloEscolhido) return []
    const linhas = (veiculos.data ?? [])
      .filter((veiculo) => !termo || normalizarBusca([veiculo.prefixo, veiculo.modelo, veiculo.marca, veiculo.placa].join(' ')).includes(termo))
      .map((veiculo) => ({ veiculo, situacao: situacaoDoVeiculo(veiculo, intervaloEscolhido, viagens.data ?? []) }))
    return linhas
  }, [veiculos.data, viagens.data, intervaloEscolhido, termo])

  const linhasMotoristas = useMemo(() => {
    if (!intervaloEscolhido) return []
    return (motoristas.data ?? [])
      .filter((motorista) => !termo || normalizarBusca(motorista.nome).includes(termo))
      .map((motorista) => ({
        motorista,
        situacao: situacaoDoMotorista(motorista, intervaloEscolhido, viagens.data ?? [], afastamentos.data ?? []),
      }))
  }, [motoristas.data, viagens.data, afastamentos.data, intervaloEscolhido, termo])

  const veiculosVisiveis = ordenar(
    linhasVeiculos.filter((linha) => mostrar === 'todos' || linha.situacao.tom === 'disponivel'),
    ordemVeiculos.coluna === 'nome' ? (linha) => linha.veiculo.prefixo : (linha) => PESO[linha.situacao.tom],
    ordemVeiculos.direcao,
  )
  const motoristasVisiveis = ordenar(
    linhasMotoristas.filter((linha) => mostrar === 'todos' || linha.situacao.tom === 'disponivel'),
    ordemMotoristas.coluna === 'nome' ? (linha) => linha.motorista.nome : (linha) => PESO[linha.situacao.tom],
    ordemMotoristas.direcao,
  )

  const livres = (linhas: { situacao: SituacaoCalculada }[]) => linhas.filter((linha) => linha.situacao.tom === 'disponivel').length

  // Ao agendar daqui, a portaria nasce com o horário da tela
  const quando = (() => {
    if (modo === 'agora') {
      const saida = proximoQuartoDeHora(agora)
      return { data: saida.data, hora: saida.hora, retorno: null as string | null }
    }
    return {
      data: horario.dataSaida,
      hora: horario.horaSaida,
      retorno: `${horario.dataRetorno}T${horario.horaRetorno}`,
    }
  })()
  const linkAgendar = (recursos: Record<string, string | undefined>) => {
    const parametros = new URLSearchParams({ data: quando.data, hora: quando.hora })
    if (quando.retorno) parametros.set('retorno', quando.retorno)
    for (const [chave, valor] of Object.entries(recursos)) if (valor) parametros.set(chave, valor)
    return `/viagens/nova?${parametros.toString()}`
  }

  const falha = [veiculos, motoristas, viagens].find((consulta) => consulta.isError)
  const carregando = [veiculos, motoristas, viagens].some((consulta) => consulta.isPending)
  const veiculosLivres = new Set(linhasVeiculos.filter((linha) => linha.situacao.tom === 'disponivel').map((linha) => linha.veiculo.id))

  const descricaoDoHorario =
    modo === 'agora'
      ? `Situação às ${formatarHora(agora.toISOString())} de hoje. Atualiza sozinha a cada minuto.`
      : intervaloEscolhido
        ? 'Situação no horário escolhido, como ao agendar uma portaria.'
        : 'Escolha a saída e o retorno.'

  return (
    <div>
      <CabecalhoDePagina
        titulo="Disponibilidade"
        descricao="Quem pode sair e quem está ocupado, com o motivo. Marque aqui o veículo em uso ou em manutenção."
        acoes={
          <Link to={linkAgendar({})} className={estiloBotao('primario')}>
            <Plus className="size-4" aria-hidden="true" />
            Nova portaria
          </Link>
        }
      />

      <div className="mt-5 flex flex-wrap items-end gap-x-3 gap-y-2">
        <Segmentado
          rotulo="Horário"
          valor={modo}
          aoMudar={setModo}
          opcoes={[
            { valor: 'agora', nome: 'Agora' },
            { valor: 'horario', nome: 'Escolher horário' },
          ]}
        />
        {modo === 'horario' && (
          <div className="flex flex-wrap items-end gap-2">
            <div className="grid grid-cols-[9.5rem_6.5rem] gap-1.5">
              <Campo rotulo="Saída" type="date" value={horario.dataSaida} onChange={(e) => setHorario({ ...horario, dataSaida: e.target.value })} />
              <Campo rotulo="Hora" type="time" value={horario.horaSaida} onChange={(e) => setHorario({ ...horario, horaSaida: e.target.value })} />
            </div>
            <div className="grid grid-cols-[9.5rem_6.5rem] gap-1.5">
              <Campo rotulo="Retorno" type="date" value={horario.dataRetorno} onChange={(e) => setHorario({ ...horario, dataRetorno: e.target.value })} />
              <Campo rotulo="Hora" type="time" value={horario.horaRetorno} onChange={(e) => setHorario({ ...horario, horaRetorno: e.target.value })} />
            </div>
          </div>
        )}
        <CampoBusca
          rotulo="Buscar veículo ou motorista"
          valor={busca}
          aoMudar={setBusca}
          placeholder="Prefixo, placa ou nome"
          className="w-full sm:w-64"
        />
        <Segmentado
          rotulo="Mostrar"
          valor={mostrar}
          aoMudar={setMostrar}
          opcoes={[
            { valor: 'todos', nome: 'Todos' },
            { valor: 'disponiveis', nome: 'Só disponíveis' },
          ]}
          className="lg:ml-auto"
        />
      </div>
      <p className={`mt-2 text-sm ${intervaloEscolhido ? 'text-grafite-suave' : 'text-perigo'}`}>{descricaoDoHorario}</p>

      {falha ? (
        <div className="mt-4"><Aviso>{mensagemDeErro(falha.error)}</Aviso></div>
      ) : carregando ? (
        <Carregando />
      ) : intervaloEscolhido ? (
        <div className="mt-3 grid items-start gap-5 2xl:grid-cols-2">
          <section aria-labelledby="titulo-veiculos">
            <div className="mb-2 flex items-baseline justify-between gap-3">
              <h2 id="titulo-veiculos" className="text-lg font-bold [font-stretch:112.5%]">Veículos da frota</h2>
              <p className="text-sm text-grafite-suave tabular-nums">
                {livres(linhasVeiculos)} de {linhasVeiculos.length} disponíveis
              </p>
            </div>
            <Tabela rotulo="Veículos e situação">
              <thead>
                <tr>
                  <ColunaOrdenavel coluna="nome" ordem={ordemVeiculos} aoOrdenar={(c) => setOrdemVeiculos((o) => proximaOrdem(o, c))} className="w-28">
                    Prefixo
                  </ColunaOrdenavel>
                  <th scope="col" className={TH}>Veículo</th>
                  <ColunaOrdenavel coluna="situacao" ordem={ordemVeiculos} aoOrdenar={(c) => setOrdemVeiculos((o) => proximaOrdem(o, c))} className="min-w-52">
                    Situação
                  </ColunaOrdenavel>
                  <th scope="col" className={`${TH} min-w-44`}>Marcar à mão</th>
                  <th scope="col" className={TH}><span className="sr-only">Agendar</span></th>
                </tr>
              </thead>
              <tbody>
                {veiculosVisiveis.map(({ veiculo, situacao }) => (
                  <tr key={veiculo.id} className={LINHA}>
                    <td className={`${TD} font-bold whitespace-nowrap`}>{veiculo.prefixo}</td>
                    <td className={`${TD} max-w-52`}>
                      <span className="block truncate">{[veiculo.marca, veiculo.modelo].filter(Boolean).join(' ') || '—'}</span>
                      <span className="block text-xs text-grafite-suave">
                        {[veiculo.placa, `${veiculo.lugares} ${veiculo.lugares === 1 ? 'lugar' : 'lugares'}`].filter(Boolean).join(', ')}
                      </span>
                    </td>
                    <td className={`${TD} max-w-72`}>
                      <IndicadorDeSituacao tom={situacao.tom} rotulo={situacao.rotulo} detalhe={situacao.detalhe} />
                    </td>
                    <td className={TD_COMPACTA}>
                      <SeletorSituacaoVeiculo
                        veiculo={veiculo}
                        salvando={alterarSituacao.isPending && alterarSituacao.variables?.veiculo.id === veiculo.id}
                        aoMudar={(motivo, previsao) => alterarSituacao.mutate({ veiculo, motivo, previsao })}
                      />
                    </td>
                    <td className={`${TD_COMPACTA} w-px`}>
                      <LinkAgendar
                        para={linkAgendar({ veiculoId: veiculo.id })}
                        rotulo={`Agendar com o ${veiculo.prefixo}`}
                        apagado={situacao.tom !== 'disponivel'}
                      />
                    </td>
                  </tr>
                ))}
              </tbody>
            </Tabela>
          </section>

          <section aria-labelledby="titulo-motoristas">
            <div className="mb-2 flex items-baseline justify-between gap-3">
              <h2 id="titulo-motoristas" className="text-lg font-bold [font-stretch:112.5%]">Motoristas</h2>
              <p className="text-sm text-grafite-suave tabular-nums">
                {livres(linhasMotoristas)} de {linhasMotoristas.length} disponíveis
              </p>
            </div>
            <Tabela rotulo="Motoristas e situação">
              <thead>
                <tr>
                  <ColunaOrdenavel coluna="nome" ordem={ordemMotoristas} aoOrdenar={(c) => setOrdemMotoristas((o) => proximaOrdem(o, c))}>
                    Motorista
                  </ColunaOrdenavel>
                  <th scope="col" className={TH}>CNH</th>
                  <ColunaOrdenavel coluna="situacao" ordem={ordemMotoristas} aoOrdenar={(c) => setOrdemMotoristas((o) => proximaOrdem(o, c))} className="min-w-52">
                    Situação
                  </ColunaOrdenavel>
                  <th scope="col" className={`${TH} min-w-44`}>Veículo preferido</th>
                  <th scope="col" className={TH}><span className="sr-only">Agendar</span></th>
                </tr>
              </thead>
              <tbody>
                {motoristasVisiveis.map(({ motorista, situacao }) => {
                  const sugerido = veiculoSugerido(motorista)
                  return (
                    <tr key={motorista.id} className={LINHA}>
                      <td className={`${TD} max-w-56`}>
                        <Link to={`/motoristas/${motorista.id}`} className="block truncate font-semibold hover:underline">
                          {motorista.nome}
                        </Link>
                      </td>
                      <td className={`${TD} whitespace-nowrap`}>{motorista.categoriaCnh}</td>
                      <td className={`${TD} max-w-72`}>
                        <IndicadorDeSituacao tom={situacao.tom} rotulo={situacao.rotulo} detalhe={situacao.detalhe} />
                      </td>
                      <td className={TD_COMPACTA}>
                        <SeletorVeiculoPreferido
                          motorista={motorista}
                          veiculos={veiculos.data ?? []}
                          salvando={definirPreferido.isPending && definirPreferido.variables?.motorista.id === motorista.id}
                          aoMudar={(veiculoId) => definirPreferido.mutate({ motorista, veiculoId })}
                        />
                      </td>
                      <td className={`${TD_COMPACTA} w-px`}>
                        <LinkAgendar
                          para={linkAgendar({
                            motoristaId: motorista.id,
                            veiculoId: sugerido && veiculosLivres.has(sugerido) ? sugerido : undefined,
                          })}
                          rotulo={`Agendar com ${motorista.nome}`}
                          apagado={situacao.tom !== 'disponivel'}
                        />
                      </td>
                    </tr>
                  )
                })}
              </tbody>
            </Tabela>
          </section>
        </div>
      ) : null}

      <AvisoFlutuante mensagem={aviso.mensagem} aoFechar={aviso.fechar} />
    </div>
  )
}

function LinkAgendar({ para, rotulo, apagado }: { para: string; rotulo: string; apagado: boolean }) {
  return (
    <Link
      to={para}
      title={rotulo}
      aria-label={rotulo}
      className={`flex h-8 items-center gap-1 rounded-md px-2 text-xs font-semibold whitespace-nowrap hover:bg-fundo ${
        apagado ? 'text-grafite-suave' : 'text-marca-texto'
      }`}
    >
      <CalendarPlus className="size-4" aria-hidden="true" />
      Agendar
    </Link>
  )
}
