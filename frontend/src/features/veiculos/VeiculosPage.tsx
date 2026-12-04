import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { Plus } from 'lucide-react'
import { useState } from 'react'
import { useSearchParams } from 'react-router'
import { ErroApi, mensagemDeErro } from '../../api/cliente'
import { api, chaves } from '../../api/endpoints'
import { AvisoFlutuante } from '../../components/AvisoFlutuante'
import { MenuDeAcoes, type AcaoDoMenu } from '../../components/MenuDeAcoes'
import { IndicadorDeSituacao } from '../../components/Situacao'
import { LINHA, LINHA_APAGADA, TD, TD_COMPACTA, TH, Tabela } from '../../components/tabela'
import { Aviso, Botao, CabecalhoDePagina, CampoBusca, Carregando, Segmentado, Superficie, Vazio } from '../../components/ui'
import { hojeIso } from '../../lib/datas'
import { situacaoDoVeiculo } from '../../lib/disponibilidade'
import { NOMES_COMBUSTIVEL, NOMES_TIPO_VEICULO, UNIDADE_CONSUMO, formatarConsumo } from '../../lib/formatar'
import { compararTexto } from '../../lib/ordenacao'
import { normalizarBusca } from '../../lib/texto'
import { useAvisoFlutuante } from '../../lib/useAvisoFlutuante'
import type { MotivoIndisponibilidade, TipoCombustivel, Veiculo, VeiculoEntrada } from '../../types/api'
import { FormVeiculo } from './FormVeiculo'

type Edicao = { modo: 'novo' } | { modo: 'editar'; veiculo: Veiculo } | null
type Aba = 'ativos' | 'desativados'

function textoDoErro(erro: unknown) {
  if (erro instanceof ErroApi && erro.choques.length > 0) return erro.choques.map((choque) => choque.mensagem).join(' ')
  return mensagemDeErro(erro)
}

const consumoResumido = (veiculo: Veiculo) =>
  (Object.entries(veiculo.consumos) as [TipoCombustivel, number][])
    .map(([combustivel, valor]) => `${NOMES_COMBUSTIVEL[combustivel]} ${formatarConsumo(valor)} ${UNIDADE_CONSUMO[combustivel]}`)
    .join(', ')

export function VeiculosPage() {
  const queryClient = useQueryClient()
  const aviso = useAvisoFlutuante()
  const [parametros, setParametros] = useSearchParams()
  const [aba, setAba] = useState<Aba>('ativos')
  const [busca, setBusca] = useState('')
  const [edicao, setEdicao] = useState<Edicao>(parametros.get('novo') ? { modo: 'novo' } : null)
  const hoje = hojeIso()
  const agora = new Date()

  const veiculos = useQuery({ queryKey: chaves.veiculos(true), queryFn: () => api.veiculos.listar(true) })
  const filtroHoje = { de: hoje, ate: hoje }
  const viagensDeHoje = useQuery({ queryKey: chaves.viagens(filtroHoje), queryFn: () => api.viagens.listar(filtroHoje) })

  const fecharEdicao = () => {
    setEdicao(null)
    if (parametros.has('novo')) setParametros({}, { replace: true })
  }

  const invalidar = () =>
    Promise.all([
      queryClient.invalidateQueries({ queryKey: chaves.todosVeiculos }),
      queryClient.invalidateQueries({ queryKey: ['disponibilidade'] }),
    ])

  const salvar = useMutation({
    mutationFn: (dados: VeiculoEntrada) =>
      edicao?.modo === 'editar' ? api.veiculos.atualizar(edicao.veiculo.id, dados) : api.veiculos.cadastrar(dados),
    onSuccess: async (salvo) => {
      await invalidar()
      aviso.sucesso(edicao?.modo === 'editar' ? `${salvo.prefixo} atualizado.` : `${salvo.prefixo} cadastrado.`)
      fecharEdicao()
    },
  })

  const alternarAtivo = useMutation({
    mutationFn: async (veiculo: Veiculo) => {
      if (veiculo.ativo) await api.veiculos.desativar(veiculo.id)
      else await api.veiculos.reativar(veiculo.id)
      return veiculo
    },
    onSuccess: async (veiculo) => {
      await invalidar()
      aviso.sucesso(veiculo.ativo ? `${veiculo.prefixo} desativado. Está na aba Desativados.` : `${veiculo.prefixo} reativado.`)
    },
    onError: (erro) => aviso.erro(textoDoErro(erro)),
  })

  const alterarSituacao = useMutation({
    mutationFn: ({ veiculo, motivo, previsao }: { veiculo: Veiculo; motivo: MotivoIndisponibilidade | null; previsao: string | null }) =>
      api.veiculos.alterarSituacao(veiculo.id, motivo, previsao),
    onSuccess: async (salvo) => {
      await invalidar()
      aviso.sucesso(salvo.indisponibilidade ? `${salvo.prefixo} fora da escala até ser liberado.` : `${salvo.prefixo} volta a seguir a agenda.`)
    },
    onError: (erro) => aviso.erro(textoDoErro(erro)),
  })

  const todos = veiculos.data ?? []
  const ativos = todos.filter((veiculo) => veiculo.ativo)
  const desativados = todos.filter((veiculo) => !veiculo.ativo)
  const termo = normalizarBusca(busca)
  const visiveis = (aba === 'ativos' ? ativos : desativados)
    .filter(
      (veiculo) =>
        !termo ||
        normalizarBusca([veiculo.prefixo, veiculo.marca, veiculo.modelo, veiculo.placa, NOMES_TIPO_VEICULO[veiculo.tipo]].join(' ')).includes(termo),
    )
    .sort((a, b) => compararTexto(a.prefixo, b.prefixo))
  const intervaloAgora = { saida: agora.toISOString(), retorno: new Date(agora.getTime() + 60_000).toISOString() }

  const acoesDoVeiculo = (veiculo: Veiculo): AcaoDoMenu[] => {
    const marcar = (motivo: MotivoIndisponibilidade | null) => () => alterarSituacao.mutate({ veiculo, motivo, previsao: null })
    const motivo = veiculo.indisponibilidade?.motivo
    const desativar: AcaoDoMenu = {
      tipo: 'botao',
      texto: veiculo.ativo ? 'Desativar' : 'Reativar',
      perigo: veiculo.ativo,
      aoClicar: () => {
        const pergunta = veiculo.ativo
          ? `Desativar ${veiculo.prefixo}? Ele sai da escala, mas as viagens antigas continuam no histórico.`
          : `Reativar ${veiculo.prefixo}?`
        if (window.confirm(pergunta)) alternarAtivo.mutate(veiculo)
      },
    }
    if (!veiculo.ativo) return [desativar]
    return [
      ...(motivo !== 'EM_USO' ? [{ tipo: 'botao' as const, texto: 'Marcar em uso', aoClicar: marcar('EM_USO') }] : []),
      ...(motivo !== 'MANUTENCAO' ? [{ tipo: 'botao' as const, texto: 'Marcar em manutenção', aoClicar: marcar('MANUTENCAO') }] : []),
      ...(motivo ? [{ tipo: 'botao' as const, texto: 'Voltar a seguir a agenda', aoClicar: marcar(null) }] : []),
      { tipo: 'link', texto: 'Ver na disponibilidade', para: '/disponibilidade' },
      desativar,
    ]
  }

  return (
    <div>
      <CabecalhoDePagina
        titulo="Veículos"
        descricao="A frota: prefixo, placa, lugares, CNH exigida e consumo. Em uso ou em manutenção se marca no menu da linha ou em Disponibilidade."
        acoes={
          !edicao && (
            <Botao icone={<Plus className="size-4" aria-hidden="true" />} onClick={() => setEdicao({ modo: 'novo' })}>
              Cadastrar veículo
            </Botao>
          )
        }
      />

      {edicao && (
        <Superficie className="mt-4 max-w-3xl p-4 sm:p-6">
          <p className="mb-4 text-lg font-bold">
            {edicao.modo === 'novo' ? 'Novo veículo' : `Editar ${edicao.veiculo.prefixo}`}
          </p>
          {edicao.modo === 'editar' && (
            <p className="-mt-2 mb-4 text-sm text-grafite-suave">
              Mudar o consumo vale para as próximas viagens. As já salvas mantêm o custo calculado na hora.
            </p>
          )}
          <FormVeiculo
            key={edicao.modo === 'editar' ? edicao.veiculo.id : 'novo'}
            veiculo={edicao.modo === 'editar' ? edicao.veiculo : undefined}
            enviando={salvar.isPending}
            aoEnviar={(dados) => salvar.mutate(dados)}
            aoCancelar={fecharEdicao}
          />
          {salvar.isError && (
            <div className="mt-4">
              <Aviso>{mensagemDeErro(salvar.error)}</Aviso>
            </div>
          )}
        </Superficie>
      )}

      <div className="mt-5 flex flex-wrap items-center gap-2">
        <Segmentado
          rotulo="Veículos ativos ou desativados"
          valor={aba}
          aoMudar={setAba}
          opcoes={[
            { valor: 'ativos', nome: 'Ativos', contagem: ativos.length },
            { valor: 'desativados', nome: 'Desativados', contagem: desativados.length },
          ]}
        />
        <CampoBusca rotulo="Buscar veículo" valor={busca} aoMudar={setBusca} placeholder="Prefixo, placa ou modelo" className="w-full sm:w-72" />
      </div>

      <div className="mt-3">
        {veiculos.isPending ? (
          <Carregando />
        ) : veiculos.isError ? (
          <Aviso>{mensagemDeErro(veiculos.error)}</Aviso>
        ) : todos.length === 0 ? (
          !edicao && (
            <Vazio
              titulo="Nenhum veículo cadastrado"
              texto="Cadastre os veículos da frota com prefixo, lugares e consumo médio. É dele que sai o custo de cada viagem."
              acao={<Botao onClick={() => setEdicao({ modo: 'novo' })}>Cadastrar veículo</Botao>}
            />
          )
        ) : visiveis.length === 0 ? (
          <Vazio
            titulo={aba === 'ativos' ? 'Nenhum veículo ativo encontrado' : 'Nenhum veículo desativado'}
            texto={aba === 'ativos' ? 'Mude a busca ou cadastre um veículo.' : 'Veículos desativados saem da escala, mas continuam no histórico das viagens.'}
          />
        ) : (
          <Tabela rotulo={aba === 'ativos' ? 'Veículos ativos' : 'Veículos desativados'}>
            <thead>
              <tr>
                <th scope="col" className={TH}>Prefixo</th>
                <th scope="col" className={`${TH} min-w-48`}>Veículo</th>
                <th scope="col" className={TH}>Placa</th>
                <th scope="col" className={`${TH} text-right`}>Lugares</th>
                <th scope="col" className={TH}>CNH</th>
                <th scope="col" className={TH}>Consumo</th>
                <th scope="col" className={`${TH} min-w-52`}>Situação agora</th>
                <th scope="col" className={TH}><span className="sr-only">Ações</span></th>
              </tr>
            </thead>
            <tbody>
              {visiveis.map((veiculo) => {
                const situacao = situacaoDoVeiculo(veiculo, intervaloAgora, viagensDeHoje.data ?? [])
                return (
                  <tr key={veiculo.id} className={veiculo.ativo ? LINHA : LINHA_APAGADA}>
                    <td className={`${TD} font-bold whitespace-nowrap`}>{veiculo.prefixo}</td>
                    <td className={`${TD} max-w-60`}>
                      <span className="block truncate">
                        {[veiculo.marca, veiculo.modelo, veiculo.ano].filter(Boolean).join(' ') || '—'}
                      </span>
                      <span className="block text-xs text-grafite-suave">{NOMES_TIPO_VEICULO[veiculo.tipo]}</span>
                    </td>
                    <td className={`${TD} whitespace-nowrap`}>{veiculo.placa ?? '—'}</td>
                    <td className={`${TD} text-right`}>{veiculo.lugares}</td>
                    <td className={TD}>{veiculo.categoriaCnh}</td>
                    <td className={`${TD} max-w-56`}>
                      <span className="block truncate text-grafite-suave" title={consumoResumido(veiculo)}>{consumoResumido(veiculo)}</span>
                    </td>
                    <td className={`${TD} max-w-72`}>
                      <IndicadorDeSituacao tom={situacao.tom} rotulo={situacao.rotulo} detalhe={situacao.detalhe} />
                    </td>
                    <td className={`${TD_COMPACTA} w-px whitespace-nowrap`}>
                      <div className="flex items-center justify-end gap-1">
                        <Botao variante="discreto" className="px-2.5 md:min-h-8" onClick={() => setEdicao({ modo: 'editar', veiculo })}>
                          Editar
                        </Botao>
                        <MenuDeAcoes rotulo={`Mais ações do ${veiculo.prefixo}`} acoes={acoesDoVeiculo(veiculo)} />
                      </div>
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
