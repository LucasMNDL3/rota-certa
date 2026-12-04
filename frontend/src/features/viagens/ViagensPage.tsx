import { useQuery } from '@tanstack/react-query'
import { Plus } from 'lucide-react'
import { useState } from 'react'
import { Link } from 'react-router'
import { mensagemDeErro } from '../../api/cliente'
import { api, chaves, type FiltroViagens } from '../../api/endpoints'
import { Aviso, CabecalhoDePagina, Campo, Carregando, Selecao, Selo, Vazio } from '../../components/ui'
import { dataEHora, hojeIso, somarDias } from '../../lib/datas'
import { NOMES_SITUACAO, descreverDestinos, formatarDataLonga, formatarMoeda, formatarPeriodo } from '../../lib/formatar'
import type { Viagem } from '../../types/api'
import { TOM_SITUACAO } from './situacao'


/** Todas as viagens de um período, agrupadas pelo dia da saída, com filtros por veículo e motorista. */
export function ViagensPage() {
  const hoje = hojeIso()
  const [de, setDe] = useState(somarDias(hoje, -7))
  const [ate, setAte] = useState(somarDias(hoje, 30))
  const [veiculoId, setVeiculoId] = useState('')
  const [motoristaId, setMotoristaId] = useState('')
  const [incluirCanceladas, setIncluirCanceladas] = useState(false)

  const periodoValido = Boolean(de && ate && de <= ate)
  const filtro: FiltroViagens = {
    de,
    ate,
    veiculoId: veiculoId || undefined,
    motoristaId: motoristaId || undefined,
    incluirCanceladas,
  }
  const viagens = useQuery({
    queryKey: chaves.viagens(filtro),
    queryFn: () => api.viagens.listar(filtro),
    enabled: periodoValido,
  })
  const veiculos = useQuery({ queryKey: chaves.veiculos(true), queryFn: () => api.veiculos.listar(true) })
  const motoristas = useQuery({ queryKey: chaves.motoristas(true), queryFn: () => api.motoristas.listar(true) })

  const porDia = new Map<string, Viagem[]>()
  for (const viagem of viagens.data ?? []) {
    const dia = dataEHora(viagem.saida).data
    porDia.set(dia, [...(porDia.get(dia) ?? []), viagem])
  }

  return (
    <div>
      <CabecalhoDePagina
        titulo="Viagens"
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

      <div className="mt-5 grid gap-3 sm:grid-cols-2 lg:grid-cols-[10rem_10rem_1fr_1fr]">
        <Campo rotulo="De" type="date" value={de} onChange={(e) => setDe(e.target.value)} />
        <Campo
          rotulo="Até"
          type="date"
          value={ate}
          onChange={(e) => setAte(e.target.value)}
          erro={periodoValido ? undefined : 'Deve ser depois do início.'}
        />
        <Selecao rotulo="Veículo" value={veiculoId} onChange={(e) => setVeiculoId(e.target.value)}>
          <option value="">Todos</option>
          {(veiculos.data ?? []).map((veiculo) => (
            <option key={veiculo.id} value={veiculo.id}>
              {veiculo.prefixo}
            </option>
          ))}
        </Selecao>
        <Selecao rotulo="Motorista" value={motoristaId} onChange={(e) => setMotoristaId(e.target.value)}>
          <option value="">Todos</option>
          {(motoristas.data ?? []).map((motorista) => (
            <option key={motorista.id} value={motorista.id}>
              {motorista.nome}
            </option>
          ))}
        </Selecao>
      </div>
      <label className="mt-3 flex min-h-11 w-fit cursor-pointer items-center gap-2 text-sm font-semibold text-asfalto-suave">
        <input
          type="checkbox"
          checked={incluirCanceladas}
          onChange={(evento) => setIncluirCanceladas(evento.target.checked)}
          className="size-5 accent-placa"
        />
        Mostrar canceladas
      </label>

      <div className="mt-4">
        {!periodoValido ? null : viagens.isPending ? (
          <Carregando />
        ) : viagens.isError ? (
          <Aviso>{mensagemDeErro(viagens.error)}</Aviso>
        ) : porDia.size === 0 ? (
          <Vazio
            titulo="Nenhuma viagem no período"
            texto="Mude o período ou os filtros, ou agende uma viagem."
            acao={
              <Link to="/viagens/nova" className="font-semibold text-placa underline">
                Agendar viagem
              </Link>
            }
          />
        ) : (
          <div className="grid gap-6">
            {[...porDia].map(([dia, doDia]) => (
              <section key={dia} aria-label={formatarDataLonga(dia)}>
                <h2 className={`font-bold ${dia === hoje ? 'text-placa-escura' : ''}`}>
                  {formatarDataLonga(dia)}
                  {dia === hoje && <span className="ml-2 text-sm font-semibold">(hoje)</span>}
                </h2>
                <ul className="mt-2 divide-y divide-linha overflow-hidden rounded-xl border border-linha bg-white">
                  {doDia.map((viagem) => (
                    <li key={viagem.id}>
                      <Link
                        to={`/viagens/${viagem.id}`}
                        className={`grid gap-x-4 gap-y-1 px-4 py-3 hover:bg-concreto sm:grid-cols-[9rem_1fr_auto] sm:items-center ${
                          viagem.situacao === 'CANCELADA' ? 'opacity-60' : ''
                        }`}
                      >
                        <span className="text-sm font-semibold text-asfalto-suave">
                          {formatarPeriodo(viagem.saida, viagem.retorno)}
                        </span>
                        <span className="min-w-0">
                          <span className="block truncate font-bold">{descreverDestinos(viagem.destinos)}</span>
                          <span className="block truncate text-sm text-asfalto-suave">
                            {viagem.veiculo.prefixo} com {viagem.motorista.nome}
                            {viagem.passageiros.length > 0 &&
                              `, ${viagem.passageiros.length} ${viagem.passageiros.length === 1 ? 'passageiro' : 'passageiros'}`}
                          </span>
                        </span>
                        <span className="flex items-center gap-3 sm:justify-end">
                          <Selo tom={TOM_SITUACAO[viagem.situacao]}>{NOMES_SITUACAO[viagem.situacao]}</Selo>
                          <span className="font-semibold">{formatarMoeda(viagem.custos.total)}</span>
                        </span>
                      </Link>
                    </li>
                  ))}
                </ul>
              </section>
            ))}
          </div>
        )}
      </div>
    </div>
  )
}
