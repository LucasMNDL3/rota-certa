import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { Pencil, Plus } from 'lucide-react'
import { useState } from 'react'
import { Link, useNavigate } from 'react-router'
import { mensagemDeErro } from '../../api/cliente'
import { api, chaves } from '../../api/endpoints'
import { Aviso, Botao, Carregando, Superficie } from '../../components/ui'
import { NOMES_COMBUSTIVEL, formatarDataLonga, formatarPrecoLitro } from '../../lib/formatar'
import type { Jornada, JornadaEntrada } from '../../types/api'
import { FormJornada } from './FormJornada'
import { ListaCorridas } from './ListaCorridas'
import { PlacarDoDia } from './PlacarDoDia'
import { SecaoDespesas } from './SecaoDespesas'

/** Tudo sobre um dia trabalhado: resultado, corridas e despesas. Usado em "Hoje" e no histórico. */
export function JornadaDetalhe({ jornada, titulo }: { jornada: Jornada; titulo?: string }) {
  const navigate = useNavigate()
  const queryClient = useQueryClient()
  const [editando, setEditando] = useState(false)

  const resumo = useQuery({ queryKey: chaves.resumoJornada(jornada.id), queryFn: () => api.relatorios.jornada(jornada.id) })
  const corridas = useQuery({ queryKey: chaves.corridas(jornada.id), queryFn: () => api.corridas.listar(jornada.id) })
  const despesas = useQuery({ queryKey: chaves.despesas(jornada.id), queryFn: () => api.despesas.listar(jornada.id) })
  const veiculos = useQuery({ queryKey: chaves.veiculos(true), queryFn: () => api.veiculos.listar(true) })

  const invalidarJornada = () =>
    Promise.all([
      queryClient.invalidateQueries({ queryKey: chaves.jornada(jornada.id) }),
      queryClient.invalidateQueries({ queryKey: chaves.todasJornadas }),
      queryClient.invalidateQueries({ queryKey: chaves.todosPeriodos }),
      queryClient.invalidateQueries({ queryKey: chaves.resumoJornada(jornada.id) }),
    ])

  const atualizar = useMutation({
    mutationFn: (dados: JornadaEntrada) => api.jornadas.atualizar(jornada.id, dados),
    onSuccess: async () => {
      await invalidarJornada()
      setEditando(false)
    },
  })

  const excluir = useMutation({
    mutationFn: () => api.jornadas.excluir(jornada.id),
    onSuccess: async () => {
      queryClient.removeQueries({ queryKey: chaves.jornada(jornada.id) })
      await invalidarJornada()
      navigate('/jornadas')
    },
  })

  return (
    <div>
      <header className="flex items-start justify-between gap-3">
        <div>
          <h1 className="text-3xl font-extrabold tracking-tight">{titulo ?? formatarDataLonga(jornada.data)}</h1>
          <p className="mt-1 text-asfalto-suave">
            {NOMES_COMBUSTIVEL[jornada.combustivel]} a {formatarPrecoLitro(jornada.precoLitro)} o litro
            {jornada.observacao && <>. {jornada.observacao}</>}
          </p>
        </div>
        {!editando && (
          <Botao variante="discreto" icone={<Pencil className="size-4" aria-hidden="true" />} onClick={() => setEditando(true)}>
            Editar
          </Botao>
        )}
      </header>

      {editando && veiculos.data && (
        <Superficie className="mt-4 p-4">
          <p className="mb-4 text-sm text-asfalto-suave">
            Mudar o preço ou o combustível vale para as próximas corridas. As já registradas mantêm o custo calculado na
            hora.
          </p>
          <FormJornada
            veiculos={veiculos.data.filter((v) => v.ativo || v.id === jornada.veiculoPadraoId)}
            padrao={jornada}
            rotuloEnviar="Salvar alterações"
            enviando={atualizar.isPending}
            aoEnviar={(dados) => atualizar.mutate(dados)}
            aoCancelar={() => setEditando(false)}
          />
          {atualizar.isError && <div className="mt-3"><Aviso>{mensagemDeErro(atualizar.error)}</Aviso></div>}
          <div className="mt-5 border-t border-linha pt-4">
            <Botao
              variante="perigo"
              carregando={excluir.isPending}
              onClick={() => {
                if (window.confirm('Excluir esta jornada? Todas as corridas e despesas dela também serão excluídas.')) {
                  excluir.mutate()
                }
              }}
            >
              Excluir jornada
            </Botao>
            {excluir.isError && <div className="mt-3"><Aviso>{mensagemDeErro(excluir.error)}</Aviso></div>}
          </div>
        </Superficie>
      )}

      <div className="mt-5">
        {resumo.isPending ? <Carregando /> : resumo.isError ? <Aviso>{mensagemDeErro(resumo.error)}</Aviso> : <PlacarDoDia resumo={resumo.data.resumo} />}
      </div>

      <Link
        to={`/jornadas/${jornada.id}/corridas/nova`}
        className="mt-5 flex min-h-14 items-center justify-center gap-2 rounded-lg bg-placa px-5 text-lg font-bold text-white hover:bg-placa-escura"
      >
        <Plus className="size-5" aria-hidden="true" />
        Registrar corrida
      </Link>

      <section aria-labelledby="titulo-corridas" className="mt-8">
        <h2 id="titulo-corridas" className="text-xl font-bold">
          Corridas
        </h2>
        <div className="mt-3">
          {corridas.isPending ? (
            <Carregando />
          ) : corridas.isError ? (
            <Aviso>{mensagemDeErro(corridas.error)}</Aviso>
          ) : corridas.data.length === 0 ? (
            <p className="text-asfalto-suave">Nenhuma corrida ainda. Registre a primeira para ver o custo do dia.</p>
          ) : (
            <ListaCorridas
              jornadaId={jornada.id}
              combustivelJornada={jornada.combustivel}
              corridas={corridas.data}
              veiculos={veiculos.data ?? []}
            />
          )}
        </div>
      </section>

      {despesas.data && <SecaoDespesas jornadaId={jornada.id} despesas={despesas.data} />}
      {despesas.isError && <Aviso>{mensagemDeErro(despesas.error)}</Aviso>}
    </div>
  )
}
