import { useQuery } from '@tanstack/react-query'
import { ChevronLeft, ChevronRight, Plus } from 'lucide-react'
import { useState } from 'react'
import { Link, useNavigate } from 'react-router'
import { mensagemDeErro } from '../../api/cliente'
import { api, chaves } from '../../api/endpoints'
import { Aviso, Botao, CabecalhoDePagina, Carregando, Opcoes, Vazio } from '../../components/ui'
import { diasDaSemana, hojeIso, inicioDaSemana, inicioDoDia, somarDias } from '../../lib/datas'
import { NOMES_TIPO_VEICULO, formatarDataCurta, formatarDataLonga } from '../../lib/formatar'
import { LinhaDoTempo, type ColunaDaAgenda } from './LinhaDoTempo'
import { ListaDaAgenda } from './ListaDaAgenda'
import { DIA_MS, SEMANA_MS } from './posicao'

const mesAno = new Intl.DateTimeFormat('pt-BR', { day: '2-digit', month: 'long', year: 'numeric', timeZone: 'UTC' })
const diaSo = new Intl.DateTimeFormat('pt-BR', { day: '2-digit', timeZone: 'UTC' })

/** "07 a 13 de dezembro de 2026" */
function descreverSemana(segunda: string) {
  const domingo = somarDias(segunda, 6)
  const inicio = new Date(`${segunda}T12:00:00Z`)
  const fim = new Date(`${domingo}T12:00:00Z`)
  if (segunda.slice(0, 7) === domingo.slice(0, 7)) return `${diaSo.format(inicio)} a ${mesAno.format(fim)}`
  return `${mesAno.format(inicio).replace(/ de \d{4}$/, '')} a ${mesAno.format(fim)}`
}

const HORAS = Array.from({ length: 24 }, (_, hora) => String(hora).padStart(2, '0'))

/**
 * Tela inicial: a frota inteira na semana ou num dia, com viagens e afastamentos (RF13).
 * A semana dá a visão geral; o dia mostra os horários com folga para ler cada viagem.
 */
export function AgendaPage() {
  const navigate = useNavigate()
  const hoje = hojeIso()
  const [escala, setEscala] = useState<'semana' | 'dia'>('semana')
  const [dia, setDia] = useState(hoje)
  const [agruparPor, setAgruparPor] = useState<'veiculo' | 'motorista'>('veiculo')
  const segunda = inicioDaSemana(dia)
  const domingo = somarDias(segunda, 6)
  const passo = escala === 'semana' ? 7 : 1

  const filtro = { de: segunda, ate: domingo }
  const viagens = useQuery({ queryKey: chaves.viagens(filtro), queryFn: () => api.viagens.listar(filtro) })
  const afastamentos = useQuery({
    queryKey: chaves.afastamentosNoPeriodo(segunda, domingo),
    queryFn: () => api.afastamentos.noPeriodo(segunda, domingo),
  })
  const veiculos = useQuery({ queryKey: chaves.veiculos(), queryFn: () => api.veiculos.listar() })
  const motoristas = useQuery({ queryKey: chaves.motoristas(), queryFn: () => api.motoristas.listar() })

  const consultas = [viagens, afastamentos, veiculos, motoristas]
  const falha = consultas.find((consulta) => consulta.isError)
  const carregando = consultas.some((consulta) => consulta.isPending)

  const linhas =
    agruparPor === 'veiculo'
      ? (veiculos.data ?? []).map((veiculo) => ({
          id: veiculo.id,
          titulo: veiculo.prefixo,
          detalhe: [NOMES_TIPO_VEICULO[veiculo.tipo], veiculo.modelo].filter(Boolean).join(' '),
        }))
      : (motoristas.data ?? []).map((motorista) => ({ id: motorista.id, titulo: motorista.nome, detalhe: `CNH ${motorista.categoriaCnh}` }))

  const totalViagens = (viagens.data ?? []).filter((viagem) => viagem.situacao !== 'CANCELADA').length
  const parametroLinha = agruparPor === 'veiculo' ? 'veiculoId' : 'motoristaId'
  const horaAtual = new Date().getHours()

  const colunas: ColunaDaAgenda[] =
    escala === 'semana'
      ? diasDaSemana(segunda).map((data) => ({
          chave: data,
          rotulo: formatarDataCurta(data).replace(/ de \w+$/, ''),
          destaque: data === hoje,
          aoClicar: () => {
            setDia(data)
            setEscala('dia')
          },
        }))
      : HORAS.map((hora, indice) => ({
          chave: hora,
          rotulo: indice % 2 === 0 ? `${hora}h` : '',
          destaque: dia === hoje && indice === horaAtual,
        }))

  function agendarEm(coluna: number, linhaId: string) {
    const destino =
      escala === 'semana'
        ? `data=${diasDaSemana(segunda)[coluna]}`
        : `data=${dia}&hora=${HORAS[coluna]}:00`
    navigate(`/viagens/nova?${destino}&${parametroLinha}=${linhaId}`)
  }

  return (
    <div>
      <CabecalhoDePagina
        titulo="Agenda"
        descricao={
          escala === 'dia'
            ? formatarDataLonga(dia)
            : carregando
              ? descreverSemana(segunda)
              : `${descreverSemana(segunda)}: ${totalViagens} ${totalViagens === 1 ? 'viagem' : 'viagens'}, ${afastamentos.data?.length ?? 0} ${
                  afastamentos.data?.length === 1 ? 'afastamento' : 'afastamentos'
                }`
        }
        acoes={
          <Link
            to="/viagens/nova"
            className="inline-flex min-h-12 items-center gap-2 rounded-lg bg-placa px-5 font-semibold text-white hover:bg-placa-escura"
          >
            <Plus className="size-4" aria-hidden="true" />
            Nova viagem
          </Link>
        }
      />

      <div className="mt-5 flex flex-wrap items-end justify-between gap-3">
        <div className="flex items-center gap-1">
          <Botao
            variante="secundario"
            aria-label={escala === 'semana' ? 'Semana anterior' : 'Dia anterior'}
            className="px-3"
            onClick={() => setDia(somarDias(dia, -passo))}
          >
            <ChevronLeft className="size-5" aria-hidden="true" />
          </Botao>
          <Botao variante="secundario" onClick={() => setDia(hoje)}>
            {escala === 'semana' ? 'Esta semana' : 'Hoje'}
          </Botao>
          <Botao
            variante="secundario"
            aria-label={escala === 'semana' ? 'Próxima semana' : 'Próximo dia'}
            className="px-3"
            onClick={() => setDia(somarDias(dia, passo))}
          >
            <ChevronRight className="size-5" aria-hidden="true" />
          </Botao>
        </div>
        <div className="hidden gap-4 md:flex">
          <Opcoes
            rotulo="Ver"
            opcoes={[
              { valor: 'semana', nome: 'Semana' },
              { valor: 'dia', nome: 'Dia' },
            ]}
            valor={escala}
            aoMudar={setEscala}
          />
          <Opcoes
            rotulo="Uma linha por"
            opcoes={[
              { valor: 'veiculo', nome: 'Veículo' },
              { valor: 'motorista', nome: 'Motorista' },
            ]}
            valor={agruparPor}
            aoMudar={setAgruparPor}
          />
        </div>
      </div>

      <div className="mt-4">
        {falha ? (
          <Aviso>{mensagemDeErro(falha.error)}</Aviso>
        ) : carregando ? (
          <Carregando />
        ) : linhas.length === 0 ? (
          <Vazio
            titulo={agruparPor === 'veiculo' ? 'Nenhum veículo na frota' : 'Nenhum motorista cadastrado'}
            texto="Cadastre veículos e motoristas para montar a agenda."
            acao={
              <Link to={agruparPor === 'veiculo' ? '/veiculos?novo=1' : '/motoristas'} className="font-semibold text-placa underline">
                {agruparPor === 'veiculo' ? 'Cadastrar veículo' : 'Cadastrar motorista'}
              </Link>
            }
          />
        ) : (
          <>
            <div className="hidden md:block">
              <LinhaDoTempo
                colunas={colunas}
                comecoMs={inicioDoDia(escala === 'semana' ? segunda : dia)}
                duracaoMs={escala === 'semana' ? SEMANA_MS : DIA_MS}
                linhas={linhas}
                agruparPor={agruparPor}
                viagens={viagens.data!}
                afastamentos={afastamentos.data!}
                aoClicarVazio={agendarEm}
              />
              <p className="mt-2 text-sm text-asfalto-suave">
                {escala === 'semana'
                  ? 'Clique no nome do dia para ver os horários, ou num espaço livre para agendar naquele dia.'
                  : 'Clique num espaço livre para agendar naquele horário.'}{' '}
                Listras amarelas e pretas: motorista afastado.
              </p>
            </div>
            <div className="md:hidden">
              <ListaDaAgenda
                segunda={segunda}
                viagens={viagens.data!}
                afastamentos={afastamentos.data!}
                motoristas={motoristas.data!}
              />
            </div>
          </>
        )}
      </div>
    </div>
  )
}
