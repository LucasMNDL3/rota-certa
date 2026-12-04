import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { ChevronLeft, Phone } from 'lucide-react'
import { useState } from 'react'
import { Link, useNavigate, useParams } from 'react-router'
import { mensagemDeErro } from '../../api/cliente'
import { api, chaves } from '../../api/endpoints'
import { PlacaMercosul } from '../../components/PlacaMercosul'
import { Aviso, Botao, Campo, Carregando, Selo, Superficie } from '../../components/ui'
import { estiloBotao } from '../../components/estiloBotao'
import {
  NOMES_SITUACAO,
  NOMES_TIPO_VEICULO,
  formatarDataHora,
  formatarDuracao,
  formatarKm,
  nomeCurto,
} from '../../lib/formatar'
import type { Viagem } from '../../types/api'
import { TOM_SITUACAO } from './situacao'
import { RoteiroDaViagem } from './RoteiroDaViagem'
import { ReciboViagem } from './ReciboViagem'
import { SecaoDespesas } from './SecaoDespesas'


export function ViagemPage() {
  const { viagemId = '' } = useParams()
  const viagem = useQuery({ queryKey: chaves.viagem(viagemId), queryFn: () => api.viagens.buscar(viagemId) })

  if (viagem.isPending) return <Carregando />
  if (viagem.isError) return <Aviso>{mensagemDeErro(viagem.error)}</Aviso>
  return <DetalheViagem viagem={viagem.data} />
}

function DetalheViagem({ viagem }: { viagem: Viagem }) {
  const queryClient = useQueryClient()
  const navigate = useNavigate()
  const [cancelando, setCancelando] = useState(false)
  const [motivo, setMotivo] = useState('')
  const cancelada = viagem.situacao === 'CANCELADA'

  const atualizarListas = () =>
    Promise.all([
      queryClient.invalidateQueries({ queryKey: chaves.todasViagens }),
      queryClient.invalidateQueries({ queryKey: ['disponibilidade'] }),
      queryClient.invalidateQueries({ queryKey: chaves.todosPeriodos }),
    ])

  const cancelar = useMutation({
    mutationFn: () => api.viagens.cancelar(viagem.id, motivo.trim() || null),
    onSuccess: async (atualizada) => {
      queryClient.setQueryData(chaves.viagem(viagem.id), atualizada)
      await atualizarListas()
      setCancelando(false)
    },
  })
  const registrarRetorno = useMutation({
    mutationFn: () => api.viagens.registrarRetorno(viagem.id),
    onSuccess: async (atualizada) => {
      queryClient.setQueryData(chaves.viagem(viagem.id), atualizada)
      await atualizarListas()
    },
  })
  const excluir = useMutation({
    mutationFn: () => api.viagens.excluir(viagem.id),
    onSuccess: async () => {
      await atualizarListas()
      navigate('/viagens', { replace: true })
    },
  })

  return (
    <div>
      <Link to="/viagens" className="inline-flex min-h-11 items-center gap-1 font-semibold text-grafite-suave hover:text-grafite md:min-h-9">
        <ChevronLeft className="size-5" aria-hidden="true" />
        Portarias
      </Link>

      <div className="mt-2 flex flex-wrap items-start justify-between gap-4">
        <div className={`min-w-0 ${cancelada ? 'opacity-60' : ''}`}>
          <h1 className="sr-only">
            {viagem.portaria ? `Portaria ${viagem.portaria}: ` : ''}viagem para {viagem.destinos.map((d) => nomeCurto(d.endereco)).join(', ')}
          </h1>
          {viagem.portaria && (
            <p className="mb-3 flex items-center gap-2 text-sm text-grafite-suave">
              Portaria <span className="selo-portaria text-base text-grafite">{viagem.portaria}</span>
            </p>
          )}
          <RoteiroDaViagem origem={viagem.origem} destinos={viagem.destinos} retornaAOrigem={viagem.retornaAOrigem} />
          <div className="mt-3 flex flex-wrap items-center gap-2">
            <Selo tom={TOM_SITUACAO[viagem.situacao]}>{NOMES_SITUACAO[viagem.situacao]}</Selo>
            <span className="font-semibold">
              {formatarDataHora(viagem.saida)} até {formatarDataHora(viagem.retorno)}
            </span>
          </div>
        </div>
        {!cancelada && (
          <div className="flex flex-wrap gap-2">
            {viagem.situacao === 'EM_ANDAMENTO' && (
              <Botao
                variante="escuro"
                carregando={registrarRetorno.isPending}
                onClick={() => {
                  if (window.confirm(`Registrar que o ${viagem.veiculo.prefixo} voltou agora? A viagem termina neste horário e o veículo fica livre.`)) {
                    registrarRetorno.mutate()
                  }
                }}
              >
                Registrar retorno agora
              </Botao>
            )}
            <Link to={`/viagens/${viagem.id}/editar`} className={estiloBotao('primario')}>
              Editar
            </Link>
            <Link to={`/viagens/nova?copiar=${viagem.id}`} className={estiloBotao('secundario')}>
              Duplicar
            </Link>
            {!cancelando && viagem.situacao !== 'CONCLUIDA' && (
              <Botao variante="secundario" onClick={() => setCancelando(true)}>
                Cancelar viagem
              </Botao>
            )}
          </div>
        )}
      </div>
      {registrarRetorno.isError && (
        <div className="mt-3"><Aviso>{mensagemDeErro(registrarRetorno.error)}</Aviso></div>
      )}

      {cancelada && (
        <div className="mt-4">
          <Aviso tom="atencao">
            Viagem cancelada{viagem.canceladaEm && ` em ${formatarDataHora(viagem.canceladaEm)}`}.
            {viagem.motivoCancelamento && ` Motivo: ${viagem.motivoCancelamento}.`} O veículo, o motorista e os passageiros
            ficaram livres nesse horário.
          </Aviso>
        </div>
      )}

      {cancelando && (
        <Superficie className="mt-4 max-w-xl p-4">
          <p className="font-bold">Cancelar esta viagem?</p>
          <p className="mt-1 text-sm text-grafite-suave">
            Ela continua no histórico, e o veículo, o motorista e os passageiros ficam livres no horário.
          </p>
          <Campo
            rotulo="Motivo"
            placeholder="Opcional"
            className="mt-3"
            value={motivo}
            onChange={(evento) => setMotivo(evento.target.value)}
          />
          {cancelar.isError && <div className="mt-3"><Aviso>{mensagemDeErro(cancelar.error)}</Aviso></div>}
          <div className="mt-4 flex flex-col-reverse gap-3 sm:flex-row sm:justify-end">
            <Botao variante="secundario" onClick={() => setCancelando(false)}>
              Manter viagem
            </Botao>
            <Botao variante="perigo" carregando={cancelar.isPending} onClick={() => cancelar.mutate()}>
              Cancelar viagem
            </Botao>
          </div>
        </Superficie>
      )}

      <div className="mt-5 grid items-start gap-5 lg:grid-cols-[minmax(0,1fr)_23rem]">
        <div className="grid gap-5">
          <Superficie className="p-4 sm:p-5">
            <h2 className="text-xl font-bold">Quem vai</h2>
            <div className="mt-3 grid gap-4 sm:grid-cols-2">
              <div className="flex items-start justify-between gap-3 rounded-lg bg-fundo p-3">
                <div className="min-w-0">
                  <p className="text-sm text-grafite-suave">Veículo</p>
                  <p className="text-lg font-bold tracking-tight [font-stretch:112.5%]">{viagem.veiculo.prefixo}</p>
                  <p className="text-sm text-grafite-suave">
                    {[NOMES_TIPO_VEICULO[viagem.veiculo.tipo], viagem.veiculo.modelo].filter(Boolean).join(' ')}
                  </p>
                </div>
                {viagem.veiculo.placa && <PlacaMercosul placa={viagem.veiculo.placa} />}
              </div>
              <div className="rounded-lg bg-fundo p-3">
                <p className="text-sm text-grafite-suave">Motorista</p>
                <Link to={`/motoristas/${viagem.motorista.id}`} className="text-lg font-bold hover:underline">
                  {viagem.motorista.nome}
                </Link>
                {viagem.motorista.telefone && (
                  <a href={`tel:${viagem.motorista.telefone}`} className="mt-1 flex items-center gap-1.5 text-sm font-semibold text-marca-texto">
                    <Phone className="size-4" aria-hidden="true" />
                    {viagem.motorista.telefone}
                  </a>
                )}
              </div>
            </div>

            <h3 className="mt-5 font-bold">
              Passageiros{' '}
              <span className="font-normal text-grafite-suave">
                ({viagem.passageiros.length} de {viagem.veiculo.lugares})
              </span>
            </h3>
            {viagem.passageiros.length === 0 ? (
              <p className="mt-1 text-grafite-suave">Sem passageiros.</p>
            ) : (
              <ul className="mt-2 divide-y divide-linha rounded-lg border border-linha">
                {viagem.passageiros.map((passageiro) => (
                  <li key={passageiro.id} className="flex flex-wrap items-baseline justify-between gap-x-3 px-3 py-2">
                    <span className="font-semibold">{passageiro.nome}</span>
                    <span className="flex flex-wrap gap-x-3 text-sm text-grafite-suave">
                      {passageiro.documento && <span>Doc. {passageiro.documento}</span>}
                      {passageiro.telefone && <span>{passageiro.telefone}</span>}
                    </span>
                  </li>
                ))}
              </ul>
            )}
          </Superficie>

          <Superficie className="p-4 sm:p-5">
            <h2 className="text-xl font-bold">Percurso</h2>
            <ol className="mt-3 grid gap-2">
              <li>
                <span className="text-sm text-grafite-suave">Sai de</span>
                <p className="font-semibold">{viagem.origem.endereco}</p>
              </li>
              {viagem.destinos.map((destino, indice) => (
                <li key={`${destino.endereco}-${indice}`}>
                  <span className="text-sm text-grafite-suave">Destino {indice + 1}</span>
                  <p className="font-semibold">{destino.endereco}</p>
                </li>
              ))}
              {viagem.retornaAOrigem && (
                <li>
                  <span className="text-sm text-grafite-suave">Volta para</span>
                  <p className="font-semibold">{viagem.origem.endereco}</p>
                </li>
              )}
            </ol>
            <p className="mt-3 text-sm text-grafite-suave">
              {formatarKm(viagem.distanciaKm)}
              {viagem.modoDistancia === 'MANUAL' ? ', informados à mão' : ', calculados pelo mapa'}
              {viagem.duracaoMinutos ? `, cerca de ${formatarDuracao(viagem.duracaoMinutos)} ao volante` : ''}.
            </p>
            {viagem.observacao && (
              <p className="mt-3 rounded-lg bg-alerta-clara px-3 py-2 text-sm">
                <span className="font-semibold">Observação:</span> {viagem.observacao}
              </p>
            )}
          </Superficie>

          <SecaoDespesas viagemId={viagem.id} despesas={viagem.despesas} />

          <div className="border-t border-linha pt-4">
            {excluir.isError && <div className="mb-3"><Aviso>{mensagemDeErro(excluir.error)}</Aviso></div>}
            <Botao
              variante="discreto"
              carregando={excluir.isPending}
              onClick={() => {
                if (window.confirm('Excluir a viagem e as despesas dela? Isso não pode ser desfeito. Para manter o histórico, cancele.')) {
                  excluir.mutate()
                }
              }}
            >
              Excluir viagem
            </Botao>
          </div>
        </div>

        <aside className="order-first lg:sticky lg:top-6 lg:order-none" aria-label="Custo da viagem">
          <ReciboViagem viagem={viagem} />
        </aside>
      </div>
    </div>
  )
}
