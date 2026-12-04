import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { ChevronLeft, ChevronRight, CopyPlus, CornerDownLeft, ExternalLink, PencilLine, Plus, XCircle } from 'lucide-react'
import { useMemo, useState } from 'react'
import { Link } from 'react-router'
import { ErroApi, mensagemDeErro } from '../../api/cliente'
import { api, chaves, type FiltroViagens } from '../../api/endpoints'
import { AvisoFlutuante } from '../../components/AvisoFlutuante'
import { CelulaSelecao, type OpcaoCelula } from '../../components/CelulaSelecao'
import { estiloBotao } from '../../components/estiloBotao'
import { MenuDeAcoes } from '../../components/MenuDeAcoes'
import { IndicadorDeSituacao } from '../../components/Situacao'
import { ColunaOrdenavel, LINHA, LINHA_APAGADA, TD, TD_COMPACTA, TH, Tabela } from '../../components/tabela'
import { Aviso, CabecalhoDePagina, CampoBusca, Carregando, Segmentado, Vazio } from '../../components/ui'
import { hojeIso } from '../../lib/datas'
import { TOM_DA_VIAGEM, bloqueioDoMotorista, bloqueioDoVeiculo, veiculoSugerido } from '../../lib/disponibilidade'
import { NOMES_SITUACAO, NOMES_TIPO_VEICULO, descreverDestinos, formatarDiaHora, formatarHora } from '../../lib/formatar'
import { ordenar, proximaOrdem, type Ordem } from '../../lib/ordenacao'
import { normalizarBusca } from '../../lib/texto'
import { useAvisoFlutuante } from '../../lib/useAvisoFlutuante'
import type { Afastamento, Motorista, SituacaoViagem, Veiculo, Viagem } from '../../types/api'

type Coluna = 'portaria' | 'saida' | 'veiculo' | 'motorista' | 'situacao'
type FiltroSituacao = 'TODAS' | SituacaoViagem

const ORDEM_SITUACAO: Record<SituacaoViagem, number> = { EM_ANDAMENTO: 0, AGENDADA: 1, CONCLUIDA: 2, CANCELADA: 3 }
const FILTROS: FiltroSituacao[] = ['TODAS', 'AGENDADA', 'EM_ANDAMENTO', 'CONCLUIDA', 'CANCELADA']
const NOMES_FILTRO: Record<FiltroSituacao, string> = {
  TODAS: 'Todas',
  AGENDADA: 'Agendadas',
  EM_ANDAMENTO: 'Em andamento',
  CONCLUIDA: 'Concluídas',
  CANCELADA: 'Canceladas',
}

const nomeDoMes = new Intl.DateTimeFormat('pt-BR', { month: 'long', year: 'numeric', timeZone: 'UTC' })

/** "2026-12" → primeiro e último dia do mês */
function diasDoMes(mes: string) {
  const [ano, numero] = mes.split('-').map(Number)
  const ultimo = new Date(Date.UTC(ano, numero, 0)).getUTCDate()
  return { de: `${mes}-01`, ate: `${mes}-${String(ultimo).padStart(2, '0')}` }
}

function somarMeses(mes: string, quantos: number) {
  const [ano, numero] = mes.split('-').map(Number)
  const data = new Date(Date.UTC(ano, numero - 1 + quantos, 1))
  return data.toISOString().slice(0, 7)
}

function tituloDoMes(mes: string) {
  const texto = nomeDoMes.format(new Date(`${mes}-01T12:00:00Z`))
  return texto.charAt(0).toUpperCase() + texto.slice(1)
}

/** Texto do erro para o aviso flutuante: todos os choques, quando a agenda recusou. */
function textoDoErro(erro: unknown) {
  if (erro instanceof ErroApi && erro.choques.length > 0) return erro.choques.map((choque) => choque.mensagem).join(' ')
  return mensagemDeErro(erro)
}

const textoDeBusca = (viagem: Viagem) =>
  normalizarBusca(
    [
      viagem.portaria,
      viagem.passageiros.map((passageiro) => passageiro.nome).join(' '),
      viagem.destinos.map((destino) => destino.endereco).join(' '),
      viagem.veiculo.prefixo,
      viagem.veiculo.placa,
      viagem.veiculo.modelo,
      viagem.motorista.nome,
      viagem.observacao,
    ]
      .filter(Boolean)
      .join(' '),
  )

/**
 * As viagens do mês numa tabela, uma linha por portaria, com as colunas da planilha da frota.
 * Veículo e motorista se trocam direto na linha; o resto da viagem se edita no formulário.
 */
export function PortariasPage() {
  const queryClient = useQueryClient()
  const aviso = useAvisoFlutuante()
  const [mes, setMes] = useState(() => hojeIso().slice(0, 7))
  const [busca, setBusca] = useState('')
  const [filtro, setFiltro] = useState<FiltroSituacao>('TODAS')
  const [ordem, setOrdem] = useState<Ordem<Coluna>>({ coluna: 'portaria', direcao: 'desc' })
  const [salvando, setSalvando] = useState<string | null>(null)

  const { de, ate } = diasDoMes(mes)
  const filtroApi: FiltroViagens = { de, ate, incluirCanceladas: true }
  const viagens = useQuery({ queryKey: chaves.viagens(filtroApi), queryFn: () => api.viagens.listar(filtroApi) })
  const veiculos = useQuery({ queryKey: chaves.veiculos(true), queryFn: () => api.veiculos.listar(true) })
  const motoristas = useQuery({ queryKey: chaves.motoristas(true), queryFn: () => api.motoristas.listar(true) })
  const afastamentos = useQuery({
    queryKey: chaves.afastamentosNoPeriodo(de, ate),
    queryFn: () => api.afastamentos.noPeriodo(de, ate),
  })

  const atualizarListas = () =>
    Promise.all([
      queryClient.invalidateQueries({ queryKey: chaves.todasViagens }),
      queryClient.invalidateQueries({ queryKey: ['disponibilidade'] }),
      queryClient.invalidateQueries({ queryKey: chaves.todosPeriodos }),
    ])

  const trocar = useMutation({
    mutationFn: ({ viagem, escala }: { viagem: Viagem; escala: { veiculoId?: string; motoristaId?: string } }) =>
      api.viagens.trocarEscala(viagem.id, escala),
    onMutate: ({ viagem }) => setSalvando(viagem.id),
    onSuccess: async (salva) => {
      await atualizarListas()
      aviso.sucesso(`${rotuloDaViagem(salva)}: ${salva.veiculo.prefixo} com ${salva.motorista.nome}.`)
    },
    onError: (erro, { viagem }) => aviso.erro(`${rotuloDaViagem(viagem)} não foi alterada. ${textoDoErro(erro)}`),
    onSettled: () => setSalvando(null),
  })

  const retornar = useMutation({
    mutationFn: (viagem: Viagem) => api.viagens.registrarRetorno(viagem.id),
    onSuccess: async (salva) => {
      await atualizarListas()
      aviso.sucesso(`${salva.veiculo.prefixo} voltou às ${formatarHora(salva.retorno)} e está livre.`)
    },
    onError: (erro) => aviso.erro(textoDoErro(erro)),
  })

  const cancelar = useMutation({
    mutationFn: ({ viagem, motivo }: { viagem: Viagem; motivo: string | null }) => api.viagens.cancelar(viagem.id, motivo),
    onSuccess: async (salva) => {
      await atualizarListas()
      aviso.sucesso(`${rotuloDaViagem(salva)} cancelada. ${salva.veiculo.prefixo} e ${salva.motorista.nome} ficaram livres.`)
    },
    onError: (erro) => aviso.erro(textoDoErro(erro)),
  })

  const todas = useMemo(() => viagens.data ?? [], [viagens.data])
  const contagem = useMemo(() => {
    const porSituacao: Record<FiltroSituacao, number> = { TODAS: 0, AGENDADA: 0, EM_ANDAMENTO: 0, CONCLUIDA: 0, CANCELADA: 0 }
    for (const viagem of todas) {
      porSituacao[viagem.situacao] += 1
      porSituacao.TODAS += 1
    }
    return porSituacao
  }, [todas])

  const visiveis = useMemo(() => {
    const termo = normalizarBusca(busca)
    const filtradas = todas.filter(
      (viagem) =>
        (filtro === 'TODAS' || viagem.situacao === filtro) &&
        (!termo || textoDeBusca(viagem).includes(termo)),
    )
    const chave: Record<Coluna, (viagem: Viagem) => string | number | null> = {
      portaria: (viagem) => viagem.portaria,
      saida: (viagem) => new Date(viagem.saida).getTime(),
      veiculo: (viagem) => viagem.veiculo.prefixo,
      motorista: (viagem) => viagem.motorista.nome,
      situacao: (viagem) => ORDEM_SITUACAO[viagem.situacao],
    }
    return ordenar(filtradas, chave[ordem.coluna], ordem.direcao)
  }, [todas, busca, filtro, ordem])

  const ordenarPor = (coluna: Coluna) =>
    setOrdem((atual) => proximaOrdem(atual, coluna, coluna === 'portaria' || coluna === 'saida' ? 'desc' : 'asc'))

  const carregando = [viagens, veiculos, motoristas].some((consulta) => consulta.isPending)
  const falha = [viagens, veiculos, motoristas].find((consulta) => consulta.isError)

  return (
    <div>
      <CabecalhoDePagina
        titulo="Portarias"
        descricao="As viagens do mês, uma por linha. Troque o veículo e o motorista direto na tabela."
        acoes={
          <Link to="/viagens/nova" className={estiloBotao('primario')}>
            <Plus className="size-4" aria-hidden="true" />
            Nova portaria
          </Link>
        }
      />

      <div className="mt-5 flex flex-wrap items-center gap-2">
        <div className="flex items-center gap-1" role="group" aria-label="Mês">
          <button
            type="button"
            onClick={() => setMes((atual) => somarMeses(atual, -1))}
            aria-label="Mês anterior"
            className={estiloBotao('secundario', 'px-2.5')}
          >
            <ChevronLeft className="size-4" aria-hidden="true" />
          </button>
          <p className="min-w-40 text-center text-[0.9375rem] font-bold [font-stretch:112.5%]" aria-live="polite">
            {tituloDoMes(mes)}
          </p>
          <button
            type="button"
            onClick={() => setMes((atual) => somarMeses(atual, 1))}
            aria-label="Próximo mês"
            className={estiloBotao('secundario', 'px-2.5')}
          >
            <ChevronRight className="size-4" aria-hidden="true" />
          </button>
          {mes !== hojeIso().slice(0, 7) && (
            <button type="button" onClick={() => setMes(hojeIso().slice(0, 7))} className={estiloBotao('discreto', 'px-3')}>
              Este mês
            </button>
          )}
        </div>
        <CampoBusca
          rotulo="Buscar nas portarias"
          valor={busca}
          aoMudar={setBusca}
          placeholder="Portaria, passageiro, cidade, prefixo ou motorista"
          className="w-full sm:w-80 lg:ml-2"
        />
        <Segmentado
          rotulo="Situação das viagens"
          valor={filtro}
          aoMudar={setFiltro}
          opcoes={FILTROS.map((valor) => ({ valor, nome: NOMES_FILTRO[valor], contagem: contagem[valor] }))}
          className="lg:ml-auto"
        />
      </div>

      <div className="mt-3">
        {falha ? (
          <Aviso>{mensagemDeErro(falha.error)}</Aviso>
        ) : carregando ? (
          <Carregando />
        ) : todas.length === 0 ? (
          <Vazio
            titulo={`Nenhuma portaria em ${tituloDoMes(mes).toLowerCase()}`}
            texto="Agende a primeira viagem do mês. O número da portaria é sugerido na hora."
            acao={
              <Link to="/viagens/nova" className={estiloBotao('primario')}>
                Nova portaria
              </Link>
            }
          />
        ) : visiveis.length === 0 ? (
          <Vazio titulo="Nada encontrado" texto="Nenhuma portaria do mês combina com a busca e o filtro escolhidos." />
        ) : (
          <Tabela rotulo={`Portarias de ${tituloDoMes(mes)}`}>
            <thead>
              <tr>
                <ColunaOrdenavel coluna="portaria" ordem={ordem} aoOrdenar={ordenarPor} className="w-20">
                  Portaria
                </ColunaOrdenavel>
                <th scope="col" className={TH}>Passageiros</th>
                <th scope="col" className={TH}>Cidades</th>
                <ColunaOrdenavel coluna="saida" ordem={ordem} aoOrdenar={ordenarPor}>
                  Saída e retorno
                </ColunaOrdenavel>
                <ColunaOrdenavel coluna="veiculo" ordem={ordem} aoOrdenar={ordenarPor} className="w-44">
                  Veículo e placa
                </ColunaOrdenavel>
                <ColunaOrdenavel coluna="motorista" ordem={ordem} aoOrdenar={ordenarPor} className="w-44">
                  Motorista
                </ColunaOrdenavel>
                <ColunaOrdenavel coluna="situacao" ordem={ordem} aoOrdenar={ordenarPor}>
                  Situação
                </ColunaOrdenavel>
                <th scope="col" className={TH}>
                  <span className="sr-only">Ações</span>
                </th>
              </tr>
            </thead>
            <tbody>
              {visiveis.map((viagem) => (
                <LinhaDaPortaria
                  key={viagem.id}
                  viagem={viagem}
                  todas={todas}
                  veiculos={veiculos.data ?? []}
                  motoristas={motoristas.data ?? []}
                  afastamentos={afastamentos.data ?? []}
                  salvando={salvando === viagem.id}
                  aoTrocar={(escala) => trocar.mutate({ viagem, escala })}
                  aoRetornar={() => {
                    if (window.confirm(`Registrar que o ${viagem.veiculo.prefixo} voltou agora? A viagem termina neste horário e o veículo fica livre.`)) {
                      retornar.mutate(viagem)
                    }
                  }}
                  aoCancelar={() => {
                    const motivo = window.prompt(`Cancelar ${rotuloDaViagem(viagem).toLowerCase()}? Escreva o motivo, se quiser.`, '')
                    if (motivo !== null) cancelar.mutate({ viagem, motivo: motivo.trim() || null })
                  }}
                />
              ))}
            </tbody>
          </Tabela>
        )}
      </div>
      {!carregando && visiveis.length > 0 && (
        <p className="mt-2 text-sm text-grafite-suave">
          {visiveis.length} {visiveis.length === 1 ? 'portaria' : 'portarias'}. Clique no número para abrir a viagem.
        </p>
      )}

      <AvisoFlutuante mensagem={aviso.mensagem} aoFechar={aviso.fechar} />
    </div>
  )
}

const rotuloDaViagem = (viagem: Viagem) => (viagem.portaria ? `Portaria ${viagem.portaria}` : 'Viagem sem portaria')

/** "04/12 16:00 a 21:30" no mesmo dia; "06/12 05:00 a 07/12 20:00" quando passa de um dia. */
function periodoCurto(viagem: Viagem) {
  const saida = formatarDiaHora(viagem.saida)
  const retorno = formatarDiaHora(viagem.retorno)
  return saida.slice(0, 5) === retorno.slice(0, 5) ? `${saida} a ${retorno.slice(6)}` : `${saida} a ${retorno}`
}

interface PropsLinha {
  viagem: Viagem
  todas: Viagem[]
  veiculos: Veiculo[]
  motoristas: Motorista[]
  afastamentos: Afastamento[]
  salvando: boolean
  aoTrocar: (escala: { veiculoId?: string; motoristaId?: string }) => void
  aoRetornar: () => void
  aoCancelar: () => void
}

function LinhaDaPortaria({ viagem, todas, veiculos, motoristas, afastamentos, salvando, aoTrocar, aoRetornar, aoCancelar }: PropsLinha) {
  const editavel = viagem.situacao === 'AGENDADA' || viagem.situacao === 'EM_ANDAMENTO'
  const motoristaDaViagem = motoristas.find((motorista) => motorista.id === viagem.motorista.id)
  const sugerido = motoristaDaViagem ? veiculoSugerido(motoristaDaViagem) : null
  const passageiros = viagem.passageiros.map((passageiro) => passageiro.nome).join(', ')
  const cidades = descreverDestinos(viagem.destinos)
  const veiculoDaViagem = veiculos.find((veiculo) => veiculo.id === viagem.veiculo.id)

  const opcoesVeiculo: OpcaoCelula[] = editavel
    ? veiculos
        .filter((veiculo) => veiculo.ativo || veiculo.id === viagem.veiculo.id)
        .map((veiculo) => {
          const atual = veiculo.id === viagem.veiculo.id
          const bloqueio = atual ? null : bloqueioDoVeiculo(veiculo, viagem, todas)
          const extras = [
            veiculo.id === sugerido && !atual && `preferido de ${viagem.motorista.nome.split(' ')[0]}`,
            bloqueio,
          ].filter(Boolean)
          return {
            valor: veiculo.id,
            texto: `${veiculo.prefixo} ${veiculo.modelo ?? NOMES_TIPO_VEICULO[veiculo.tipo]}${extras.length ? ` (${extras.join(', ')})` : ''}`,
            desabilitada: Boolean(bloqueio),
          }
        })
    : []

  const opcoesMotorista: OpcaoCelula[] = editavel
    ? motoristas
        .filter((motorista) => motorista.ativo || motorista.id === viagem.motorista.id)
        .map((motorista) => {
          const atual = motorista.id === viagem.motorista.id
          const bloqueio = atual ? null : bloqueioDoMotorista(motorista, viagem, todas, afastamentos)
          const prefere = veiculoSugerido(motorista) === viagem.veiculo.id
          const extras = [prefere && !atual && `costuma usar o ${viagem.veiculo.prefixo}`, bloqueio].filter(Boolean)
          return {
            valor: motorista.id,
            texto: `${motorista.nome}${extras.length ? ` (${extras.join(', ')})` : ''}`,
            desabilitada: Boolean(bloqueio),
          }
        })
    : []

  return (
    <tr className={viagem.situacao === 'CANCELADA' ? LINHA_APAGADA : LINHA}>
      <td className={TD}>
        {viagem.portaria ? (
          <Link to={`/viagens/${viagem.id}`} className="selo-portaria hover:border-grafite" title="Abrir a viagem">
            {viagem.portaria}
          </Link>
        ) : (
          <Link to={`/viagens/${viagem.id}`} className="text-grafite-suave underline-offset-2 hover:underline" title="Abrir a viagem">
            sem nº
          </Link>
        )}
      </td>
      <td className={`${TD} max-w-[11rem]`}>
        <span className="block truncate" title={passageiros || viagem.observacao || undefined}>
          {passageiros || <span className="text-grafite-suave">{viagem.observacao ?? '—'}</span>}
        </span>
      </td>
      <td className={`${TD} max-w-[9rem]`}>
        <span className="block truncate" title={cidades}>
          {cidades}
        </span>
      </td>
      <td className={`${TD} whitespace-nowrap`}>{periodoCurto(viagem)}</td>
      <td className={`${TD_COMPACTA} max-w-44`} title={[viagem.veiculo.modelo, veiculoDaViagem?.marca].filter(Boolean).join(', ') || undefined}>
        <CelulaSelecao
          rotulo={`Veículo da ${rotuloDaViagem(viagem).toLowerCase()}`}
          valor={viagem.veiculo.id}
          opcoes={opcoesVeiculo}
          aoMudar={(veiculoId) => veiculoId !== viagem.veiculo.id && aoTrocar({ veiculoId })}
          salvando={salvando}
          desabilitada={!editavel}
          exibicao={
            <>
              <span className="font-bold">{viagem.veiculo.prefixo}</span>{' '}
              <span className="text-grafite-suave">{viagem.veiculo.placa ?? NOMES_TIPO_VEICULO[viagem.veiculo.tipo]}</span>
            </>
          }
        />
      </td>
      <td className={`${TD_COMPACTA} max-w-44`}>
        <CelulaSelecao
          rotulo={`Motorista da ${rotuloDaViagem(viagem).toLowerCase()}`}
          valor={viagem.motorista.id}
          opcoes={opcoesMotorista}
          aoMudar={(motoristaId) => motoristaId !== viagem.motorista.id && aoTrocar({ motoristaId })}
          salvando={salvando}
          desabilitada={!editavel}
          exibicao={viagem.motorista.nome}
        />
      </td>
      <td className={`${TD} whitespace-nowrap`}>
        <IndicadorDeSituacao tom={TOM_DA_VIAGEM[viagem.situacao]} rotulo={NOMES_SITUACAO[viagem.situacao]} />
      </td>
      <td className={`${TD_COMPACTA} w-px whitespace-nowrap`}>
        <div className="flex items-center justify-end gap-1">
          {viagem.situacao === 'EM_ANDAMENTO' && (
            <button
              type="button"
              onClick={aoRetornar}
              className="flex h-8 items-center gap-1 rounded-md border border-linha-forte bg-white px-2 text-xs font-semibold hover:border-grafite"
              title="O veículo voltou antes do previsto"
            >
              <CornerDownLeft className="size-3.5" aria-hidden="true" />
              Voltou
            </button>
          )}
          <MenuDeAcoes
            rotulo={`Mais ações da ${rotuloDaViagem(viagem).toLowerCase()}`}
            acoes={[
              { tipo: 'link', texto: 'Abrir', para: `/viagens/${viagem.id}`, icone: <ExternalLink className="size-4" aria-hidden="true" /> },
              ...(viagem.situacao !== 'CANCELADA'
                ? [{ tipo: 'link' as const, texto: 'Editar', para: `/viagens/${viagem.id}/editar`, icone: <PencilLine className="size-4" aria-hidden="true" /> }]
                : []),
              { tipo: 'link', texto: 'Duplicar', para: `/viagens/nova?copiar=${viagem.id}`, icone: <CopyPlus className="size-4" aria-hidden="true" /> },
              ...(editavel
                ? [{ tipo: 'botao' as const, texto: 'Cancelar', aoClicar: aoCancelar, perigo: true, icone: <XCircle className="size-4" aria-hidden="true" /> }]
                : []),
            ]}
          />
        </div>
      </td>
    </tr>
  )
}
