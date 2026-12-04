import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { ChevronRight, Plus } from 'lucide-react'
import { useState } from 'react'
import { Link } from 'react-router'
import { mensagemDeErro } from '../../api/cliente'
import { api, chaves } from '../../api/endpoints'
import { AvisoFlutuante } from '../../components/AvisoFlutuante'
import { IndicadorDeSituacao } from '../../components/Situacao'
import { LINHA, LINHA_APAGADA, TD, TD_COMPACTA, TH, Tabela } from '../../components/tabela'
import { Aviso, Botao, CabecalhoDePagina, CampoBusca, Carregando, Segmentado, Selo, Superficie, Vazio } from '../../components/ui'
import { cnhVencidaEm } from '../../lib/cnh'
import { hojeIso, somarDias } from '../../lib/datas'
import { situacaoDoMotorista } from '../../lib/disponibilidade'
import { formatarDiaMes } from '../../lib/formatar'
import { compararTexto } from '../../lib/ordenacao'
import { normalizarBusca } from '../../lib/texto'
import { useAvisoFlutuante } from '../../lib/useAvisoFlutuante'
import type { Motorista, MotoristaEntrada } from '../../types/api'
import { SeletorVeiculoPreferido } from '../disponibilidade/SeletorVeiculoPreferido'
import { FormMotorista } from './FormMotorista'

type Aba = 'ativos' | 'desativados'

export function MotoristasPage() {
  const queryClient = useQueryClient()
  const aviso = useAvisoFlutuante()
  const [novo, setNovo] = useState(false)
  const [aba, setAba] = useState<Aba>('ativos')
  const [busca, setBusca] = useState('')
  const hoje = hojeIso()
  const agora = new Date()

  const motoristas = useQuery({ queryKey: chaves.motoristas(true), queryFn: () => api.motoristas.listar(true) })
  const veiculos = useQuery({ queryKey: chaves.veiculos(true), queryFn: () => api.veiculos.listar(true) })
  const filtroHoje = { de: hoje, ate: hoje }
  const viagensDeHoje = useQuery({ queryKey: chaves.viagens(filtroHoje), queryFn: () => api.viagens.listar(filtroHoje) })
  const afastamentosDeHoje = useQuery({
    queryKey: chaves.afastamentosNoPeriodo(hoje, hoje),
    queryFn: () => api.afastamentos.noPeriodo(hoje, hoje),
  })

  const cadastrar = useMutation({
    mutationFn: (dados: MotoristaEntrada) => api.motoristas.cadastrar(dados),
    onSuccess: async (salvo) => {
      await queryClient.invalidateQueries({ queryKey: chaves.todosMotoristas })
      aviso.sucesso(`${salvo.nome} cadastrado.`)
      setNovo(false)
    },
  })

  const definirPreferido = useMutation({
    mutationFn: ({ motorista, veiculoId }: { motorista: Motorista; veiculoId: string | null }) =>
      api.motoristas.definirVeiculoPreferido(motorista.id, veiculoId),
    onSuccess: async (salvo) => {
      await queryClient.invalidateQueries({ queryKey: chaves.todosMotoristas })
      const preferido = veiculos.data?.find((veiculo) => veiculo.id === salvo.veiculoPreferidoId)
      aviso.sucesso(preferido ? `${salvo.nome} prefere o ${preferido.prefixo}.` : `${salvo.nome} ficou sem veículo preferido.`)
    },
    onError: (erro) => aviso.erro(mensagemDeErro(erro)),
  })

  const todos = motoristas.data ?? []
  const ativos = todos.filter((motorista) => motorista.ativo)
  const desativados = todos.filter((motorista) => !motorista.ativo)
  const termo = normalizarBusca(busca)
  const visiveis = (aba === 'ativos' ? ativos : desativados)
    .filter((motorista) => !termo || normalizarBusca(`${motorista.nome} ${motorista.telefone ?? ''}`).includes(termo))
    .sort((a, b) => compararTexto(a.nome, b.nome))
  const intervaloAgora = { saida: agora.toISOString(), retorno: new Date(agora.getTime() + 60_000).toISOString() }

  return (
    <div>
      <CabecalhoDePagina
        titulo="Motoristas"
        descricao="CNH, situação agora e o veículo que cada um costuma usar. Clique no nome para ver os afastamentos."
        acoes={
          !novo && (
            <Botao icone={<Plus className="size-4" aria-hidden="true" />} onClick={() => setNovo(true)}>
              Cadastrar motorista
            </Botao>
          )
        }
      />

      {novo && (
        <Superficie className="mt-4 max-w-3xl p-4 sm:p-6">
          <p className="mb-4 text-lg font-bold">Novo motorista</p>
          <FormMotorista enviando={cadastrar.isPending} aoEnviar={(d) => cadastrar.mutate(d)} aoCancelar={() => setNovo(false)} />
          {cadastrar.isError && (
            <div className="mt-4">
              <Aviso>{mensagemDeErro(cadastrar.error)}</Aviso>
            </div>
          )}
        </Superficie>
      )}

      <div className="mt-5 flex flex-wrap items-center gap-2">
        <Segmentado
          rotulo="Motoristas ativos ou desativados"
          valor={aba}
          aoMudar={setAba}
          opcoes={[
            { valor: 'ativos', nome: 'Ativos', contagem: ativos.length },
            { valor: 'desativados', nome: 'Desativados', contagem: desativados.length },
          ]}
        />
        <CampoBusca rotulo="Buscar motorista" valor={busca} aoMudar={setBusca} placeholder="Nome ou telefone" className="w-full sm:w-72" />
      </div>

      <div className="mt-3">
        {motoristas.isPending ? (
          <Carregando />
        ) : motoristas.isError ? (
          <Aviso>{mensagemDeErro(motoristas.error)}</Aviso>
        ) : todos.length === 0 ? (
          !novo && (
            <Vazio
              titulo="Nenhum motorista cadastrado"
              texto="Cadastre os motoristas com a categoria e a validade da CNH para escalá-los nas viagens."
              acao={<Botao onClick={() => setNovo(true)}>Cadastrar motorista</Botao>}
            />
          )
        ) : visiveis.length === 0 ? (
          <Vazio
            titulo={aba === 'ativos' ? 'Nenhum motorista encontrado' : 'Nenhum motorista desativado'}
            texto={aba === 'ativos' ? 'Mude a busca ou cadastre um motorista.' : 'Motoristas desativados saem da escala, mas continuam no histórico das viagens.'}
          />
        ) : (
          <Tabela rotulo={aba === 'ativos' ? 'Motoristas ativos' : 'Motoristas desativados'}>
            <thead>
              <tr>
                <th scope="col" className={`${TH} min-w-52`}>Motorista</th>
                <th scope="col" className={TH}>Telefone</th>
                <th scope="col" className={TH}>CNH</th>
                <th scope="col" className={`${TH} min-w-40`}>Validade da CNH</th>
                <th scope="col" className={`${TH} min-w-56`}>Situação agora</th>
                <th scope="col" className={`${TH} min-w-48`}>Veículo preferido</th>
                <th scope="col" className={TH}><span className="sr-only">Abrir</span></th>
              </tr>
            </thead>
            <tbody>
              {visiveis.map((motorista) => {
                const vencida = cnhVencidaEm(motorista.validadeCnh, hoje)
                const venceLogo = !vencida && motorista.validadeCnh <= somarDias(hoje, 30)
                const situacao = situacaoDoMotorista(motorista, intervaloAgora, viagensDeHoje.data ?? [], afastamentosDeHoje.data ?? [])
                return (
                  <tr key={motorista.id} className={motorista.ativo ? LINHA : LINHA_APAGADA}>
                    <td className={`${TD} max-w-64`}>
                      <Link to={`/motoristas/${motorista.id}`} className="block truncate font-semibold hover:underline">
                        {motorista.nome}
                      </Link>
                    </td>
                    <td className={`${TD} whitespace-nowrap text-grafite-suave`}>{motorista.telefone ?? '—'}</td>
                    <td className={TD}>{motorista.categoriaCnh}</td>
                    <td className={`${TD} whitespace-nowrap`}>
                      {formatarDiaMes(motorista.validadeCnh)}/{motorista.validadeCnh.slice(0, 4)}{' '}
                      {vencida && <Selo tom="perigo">vencida</Selo>}
                      {venceLogo && <Selo tom="alerta">vence logo</Selo>}
                    </td>
                    <td className={`${TD} max-w-72`}>
                      <IndicadorDeSituacao tom={situacao.tom} rotulo={situacao.rotulo} detalhe={situacao.detalhe} />
                    </td>
                    <td className={TD_COMPACTA}>
                      {motorista.ativo ? (
                        <SeletorVeiculoPreferido
                          motorista={motorista}
                          veiculos={veiculos.data ?? []}
                          salvando={definirPreferido.isPending && definirPreferido.variables?.motorista.id === motorista.id}
                          aoMudar={(veiculoId) => definirPreferido.mutate({ motorista, veiculoId })}
                        />
                      ) : (
                        <span className="px-1.5 text-grafite-suave">—</span>
                      )}
                    </td>
                    <td className={`${TD_COMPACTA} w-px`}>
                      <Link
                        to={`/motoristas/${motorista.id}`}
                        aria-label={`Abrir ${motorista.nome}`}
                        className="flex size-8 items-center justify-center rounded-md text-grafite-suave hover:bg-fundo hover:text-grafite"
                      >
                        <ChevronRight className="size-4" aria-hidden="true" />
                      </Link>
                    </td>
                  </tr>
                )
              })}
            </tbody>
          </Tabela>
        )}
      </div>

      <AvisoFlutuante mensagem={aviso.mensagem} aoFechar={aviso.fechar} />
    </div>
  )
}
