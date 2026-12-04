import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { Car, Caravan, Plus, Truck, Wrench } from 'lucide-react'
import { useState } from 'react'
import { useSearchParams } from 'react-router'
import { mensagemDeErro } from '../../api/cliente'
import { api, chaves } from '../../api/endpoints'
import { Aviso, Botao, CabecalhoDePagina, Carregando, Selo, Superficie, Vazio } from '../../components/ui'
import {
  NOMES_COMBUSTIVEL,
  NOMES_TIPO_VEICULO,
  UNIDADE_CONSUMO,
  formatarConsumo,
  formatarCustoPorKm,
} from '../../lib/formatar'
import type { TipoCombustivel, TipoVeiculo, Veiculo, VeiculoEntrada } from '../../types/api'
import { PlacaMercosul } from '../../components/PlacaMercosul'
import { FormVeiculo } from './FormVeiculo'

type Edicao = { modo: 'novo' } | { modo: 'editar'; veiculo: Veiculo } | null

const ICONES: Record<TipoVeiculo, typeof Car> = {
  CARRO: Car,
  CAMINHONETE: Truck,
  VAN: Caravan,
  CAMINHAO: Truck,
  GUINCHO: Wrench,
}

export function VeiculosPage() {
  const queryClient = useQueryClient()
  const [parametros, setParametros] = useSearchParams()
  const [mostrarInativos, setMostrarInativos] = useState(false)
  const [edicao, setEdicao] = useState<Edicao>(parametros.get('novo') ? { modo: 'novo' } : null)

  const veiculos = useQuery({
    queryKey: chaves.veiculos(mostrarInativos),
    queryFn: () => api.veiculos.listar(mostrarInativos),
  })

  const fecharEdicao = () => {
    setEdicao(null)
    if (parametros.has('novo')) setParametros({}, { replace: true })
  }

  const invalidar = () => queryClient.invalidateQueries({ queryKey: chaves.todosVeiculos })

  const salvar = useMutation({
    mutationFn: (dados: VeiculoEntrada) =>
      edicao?.modo === 'editar' ? api.veiculos.atualizar(edicao.veiculo.id, dados) : api.veiculos.cadastrar(dados),
    onSuccess: async () => {
      await invalidar()
      fecharEdicao()
    },
  })

  const alternarAtivo = useMutation({
    mutationFn: async (veiculo: Veiculo) => {
      if (veiculo.ativo) await api.veiculos.desativar(veiculo.id)
      else await api.veiculos.reativar(veiculo.id)
    },
    onSuccess: invalidar,
  })

  return (
    <div>
      <CabecalhoDePagina
        titulo="Veículos"
        descricao="A frota: prefixo, lugares, CNH exigida e consumo de cada veículo."
        acoes={
          !edicao && (
            <Botao
              variante="secundario"
              icone={<Plus className="size-4" aria-hidden="true" />}
              onClick={() => setEdicao({ modo: 'novo' })}
            >
              Cadastrar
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
            <p className="-mt-2 mb-4 text-sm text-asfalto-suave">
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

      <label className="mt-5 flex min-h-11 w-fit cursor-pointer items-center gap-2 text-sm font-semibold text-asfalto-suave">
        <input
          type="checkbox"
          checked={mostrarInativos}
          onChange={(evento) => setMostrarInativos(evento.target.checked)}
          className="size-5 accent-placa"
        />
        Mostrar desativados
      </label>

      {alternarAtivo.isError && <Aviso>{mensagemDeErro(alternarAtivo.error)}</Aviso>}

      {veiculos.isPending ? (
        <Carregando />
      ) : veiculos.isError ? (
        <Aviso>{mensagemDeErro(veiculos.error)}</Aviso>
      ) : veiculos.data.length === 0 ? (
        !edicao && (
          <Vazio
            titulo="Nenhum veículo cadastrado"
            texto="Cadastre os veículos da frota com prefixo, lugares e consumo médio. É dele que sai o custo de cada viagem."
            acao={<Botao onClick={() => setEdicao({ modo: 'novo' })}>Cadastrar veículo</Botao>}
          />
        )
      ) : (
        <ul className="mt-2 grid gap-3 sm:grid-cols-2 xl:grid-cols-3">
          {veiculos.data.map((veiculo) => (
            <li key={veiculo.id}>
              <CartaoVeiculo
                veiculo={veiculo}
                aoEditar={() => setEdicao({ modo: 'editar', veiculo })}
                aoAlternarAtivo={() => {
                  const pergunta = veiculo.ativo
                    ? `Desativar ${veiculo.prefixo}? Ele sai da escala, mas as viagens antigas continuam no histórico.`
                    : `Reativar ${veiculo.prefixo}?`
                  if (window.confirm(pergunta)) alternarAtivo.mutate(veiculo)
                }}
              />
            </li>
          ))}
        </ul>
      )}
    </div>
  )
}

function CartaoVeiculo({
  veiculo,
  aoEditar,
  aoAlternarAtivo,
}: {
  veiculo: Veiculo
  aoEditar: () => void
  aoAlternarAtivo: () => void
}) {
  const Icone = ICONES[veiculo.tipo]
  const descricao = [NOMES_TIPO_VEICULO[veiculo.tipo], veiculo.marca, veiculo.modelo, veiculo.ano]
    .filter(Boolean)
    .join(' ')
  const consumos = Object.entries(veiculo.consumos) as [TipoCombustivel, number][]

  return (
    <Superficie className={`flex h-full flex-col p-4 ${veiculo.ativo ? '' : 'opacity-70'}`}>
      <div className="flex items-start gap-3">
        <span className="flex size-11 shrink-0 items-center justify-center rounded-lg bg-concreto">
          <Icone className="size-6" aria-hidden="true" />
        </span>
        <div className="min-w-0 flex-1">
          <p className="truncate text-lg font-extrabold tracking-tight">{veiculo.prefixo}</p>
          <p className="truncate text-sm text-asfalto-suave">{descricao}</p>
          {!veiculo.ativo && <p className="text-sm font-semibold text-prejuizo">Desativado</p>}
        </div>
        {veiculo.placa && <PlacaMercosul placa={veiculo.placa} />}
      </div>

      <div className="mt-3 flex flex-wrap gap-1.5">
        <Selo>{veiculo.lugares === 1 ? '1 passageiro' : `${veiculo.lugares} passageiros`}</Selo>
        <Selo>CNH {veiculo.categoriaCnh}</Selo>
      </div>

      <dl className="mt-4 grid gap-1">
        {consumos.map(([combustivel, valor]) => (
          <div key={combustivel} className="flex justify-between gap-3 text-sm">
            <dt className="text-asfalto-suave">{NOMES_COMBUSTIVEL[combustivel]}</dt>
            <dd className="font-semibold">
              {formatarConsumo(valor)} {UNIDADE_CONSUMO[combustivel]}
            </dd>
          </div>
        ))}
        <div className="mt-1 flex justify-between gap-3 border-t border-linha pt-2 text-sm">
          <dt className="text-asfalto-suave">
            Desgaste médio
            <span className="block text-xs">pneus, manutenção e desvalorização</span>
          </dt>
          <dd className="font-semibold">{formatarCustoPorKm(veiculo.custoDesgastePorKm)}</dd>
        </div>
      </dl>

      <div className="mt-auto flex gap-2 pt-4">
        <Botao variante="secundario" className="flex-1" onClick={aoEditar}>
          Editar
        </Botao>
        <Botao variante={veiculo.ativo ? 'discreto' : 'secundario'} className="flex-1" onClick={aoAlternarAtivo}>
          {veiculo.ativo ? 'Desativar' : 'Reativar'}
        </Botao>
      </div>
    </Superficie>
  )
}
