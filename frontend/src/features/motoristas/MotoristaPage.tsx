import { zodResolver } from '@hookform/resolvers/zod'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { ChevronLeft, Phone, Trash2 } from 'lucide-react'
import { useState } from 'react'
import { Controller, useForm } from 'react-hook-form'
import { Link, useParams } from 'react-router'
import { z } from 'zod'
import { mensagemDeErro } from '../../api/cliente'
import { api, chaves } from '../../api/endpoints'
import { AvisoDeErro } from '../../components/AvisoDeChoques'
import { Aviso, Botao, Campo, Carregando, Opcoes, Selo, Superficie, Vazio } from '../../components/ui'
import { cnhVencidaEm } from '../../lib/cnh'
import { hojeIso, somarDias } from '../../lib/datas'
import { NOMES_AFASTAMENTO, descreverDestinos, formatarDiaMes, formatarPeriodo } from '../../lib/formatar'
import { textoOuNulo } from '../../lib/validacao'
import type { Afastamento, AfastamentoEntrada, Motorista, MotoristaEntrada, TipoAfastamento } from '../../types/api'
import { FormMotorista } from './FormMotorista'

const TIPOS: TipoAfastamento[] = ['FERIAS', 'ATESTADO', 'FOLGA', 'LICENCA', 'OUTRO']

export function MotoristaPage() {
  const { motoristaId = '' } = useParams()
  const motorista = useQuery({ queryKey: chaves.motorista(motoristaId), queryFn: () => api.motoristas.buscar(motoristaId) })

  if (motorista.isPending) return <Carregando />
  if (motorista.isError) return <Aviso>{mensagemDeErro(motorista.error)}</Aviso>
  return <DetalheMotorista motorista={motorista.data} />
}

function DetalheMotorista({ motorista }: { motorista: Motorista }) {
  const queryClient = useQueryClient()
  const [editando, setEditando] = useState(false)
  const hoje = hojeIso()

  const invalidar = () =>
    Promise.all([
      queryClient.invalidateQueries({ queryKey: chaves.motorista(motorista.id) }),
      queryClient.invalidateQueries({ queryKey: chaves.todosMotoristas }),
    ])

  const salvar = useMutation({
    mutationFn: (dados: MotoristaEntrada) => api.motoristas.atualizar(motorista.id, dados),
    onSuccess: async () => {
      await invalidar()
      setEditando(false)
    },
  })
  const alternarAtivo = useMutation({
    mutationFn: async () => {
      if (motorista.ativo) await api.motoristas.desativar(motorista.id)
      else await api.motoristas.reativar(motorista.id)
    },
    onSuccess: invalidar,
  })

  const filtroProximas = { de: hoje, ate: somarDias(hoje, 60), motoristaId: motorista.id }
  const proximas = useQuery({ queryKey: chaves.viagens(filtroProximas), queryFn: () => api.viagens.listar(filtroProximas) })
  const vencida = cnhVencidaEm(motorista.validadeCnh, hoje)

  return (
    <div className="max-w-3xl">
      <Link to="/motoristas" className="inline-flex min-h-11 items-center gap-1 font-semibold text-grafite-suave hover:text-grafite">
        <ChevronLeft className="size-5" aria-hidden="true" />
        Motoristas
      </Link>

      <div className="mt-2 flex flex-wrap items-start justify-between gap-3">
        <div>
          <h1 className="text-[1.75rem] font-bold leading-tight tracking-tight sm:text-[2rem]">{motorista.nome}</h1>
          <div className="mt-2 flex flex-wrap items-center gap-1.5">
            <Selo>CNH {motorista.categoriaCnh}</Selo>
            <Selo tom={vencida ? 'perigo' : 'neutro'}>
              {vencida ? 'Vencida em' : 'Válida até'} {formatarDiaMes(motorista.validadeCnh)}/{motorista.validadeCnh.slice(0, 4)}
            </Selo>
            {!motorista.ativo && <Selo tom="perigo">Desativado</Selo>}
          </div>
          {motorista.telefone && (
            <a href={`tel:${motorista.telefone}`} className="mt-3 inline-flex min-h-11 items-center gap-2 font-semibold text-marca-texto">
              <Phone className="size-4" aria-hidden="true" />
              {motorista.telefone}
            </a>
          )}
        </div>
        {!editando && (
          <div className="flex gap-2">
            <Botao variante="secundario" onClick={() => setEditando(true)}>
              Editar
            </Botao>
            <Botao
              variante="discreto"
              carregando={alternarAtivo.isPending}
              onClick={() => {
                const pergunta = motorista.ativo
                  ? `Desativar ${motorista.nome}? Ele sai da escala, mas as viagens antigas continuam no histórico.`
                  : `Reativar ${motorista.nome}?`
                if (window.confirm(pergunta)) alternarAtivo.mutate()
              }}
            >
              {motorista.ativo ? 'Desativar' : 'Reativar'}
            </Botao>
          </div>
        )}
      </div>

      {editando && (
        <Superficie className="mt-4 p-4 sm:p-6">
          <FormMotorista motorista={motorista} enviando={salvar.isPending} aoEnviar={(d) => salvar.mutate(d)} aoCancelar={() => setEditando(false)} />
          {salvar.isError && (
            <div className="mt-4">
              <Aviso>{mensagemDeErro(salvar.error)}</Aviso>
            </div>
          )}
        </Superficie>
      )}
      {alternarAtivo.isError && <div className="mt-3"><Aviso>{mensagemDeErro(alternarAtivo.error)}</Aviso></div>}

      <SecaoAfastamentos motoristaId={motorista.id} />

      <section className="mt-8" aria-labelledby="titulo-proximas">
        <h2 id="titulo-proximas" className="text-xl font-bold">
          Próximas viagens
        </h2>
        {proximas.isPending ? (
          <Carregando />
        ) : proximas.isError ? (
          <Aviso>{mensagemDeErro(proximas.error)}</Aviso>
        ) : proximas.data.length === 0 ? (
          <p className="mt-2 text-grafite-suave">Nenhuma viagem nos próximos 60 dias.</p>
        ) : (
          <ul className="mt-3 grid gap-2">
            {proximas.data.map((viagem) => (
              <li key={viagem.id}>
                <Link
                  to={`/viagens/${viagem.id}`}
                  className="flex flex-wrap items-baseline justify-between gap-2 rounded-lg border border-linha bg-white px-4 py-3 hover:border-grafite-suave"
                >
                  <span className="font-semibold">
                    {viagem.veiculo.prefixo} para {descreverDestinos(viagem.destinos)}
                  </span>
                  <span className="text-sm text-grafite-suave">{formatarPeriodo(viagem.saida, viagem.retorno)}</span>
                </Link>
              </li>
            ))}
          </ul>
        )}
      </section>
    </div>
  )
}

const esquemaAfastamento = z
  .object({
    tipo: z.enum(['FERIAS', 'ATESTADO', 'FOLGA', 'LICENCA', 'OUTRO']),
    inicio: z.string().regex(/^\d{4}-\d{2}-\d{2}$/, 'Informe o primeiro dia.'),
    fim: z.string().regex(/^\d{4}-\d{2}-\d{2}$/, 'Informe o último dia.'),
    observacao: z.string().max(300),
  })
  .refine((v) => v.fim >= v.inicio, { path: ['fim'], message: 'O último dia deve ser igual ou depois do primeiro.' })
  .refine((v) => v.tipo !== 'OUTRO' || v.observacao.trim() !== '', {
    path: ['observacao'],
    message: 'Descreva o motivo.',
  })

type ValoresAfastamento = z.infer<typeof esquemaAfastamento>

/** Férias, atestados, folgas e licenças: dias em que o motorista não pode ser escalado (RF04). */
function SecaoAfastamentos({ motoristaId }: { motoristaId: string }) {
  const queryClient = useQueryClient()
  const [aberto, setAberto] = useState(false)
  const afastamentos = useQuery({
    queryKey: chaves.afastamentosDoMotorista(motoristaId),
    queryFn: () => api.afastamentos.doMotorista(motoristaId),
  })

  const {
    register,
    control,
    handleSubmit,
    reset,
    formState: { errors },
  } = useForm<ValoresAfastamento>({
    resolver: zodResolver(esquemaAfastamento),
    defaultValues: { tipo: 'FERIAS', inicio: hojeIso(), fim: hojeIso(), observacao: '' },
  })

  const invalidar = () => queryClient.invalidateQueries({ queryKey: chaves.todosAfastamentos })

  const registrar = useMutation({
    mutationFn: (dados: AfastamentoEntrada) => api.afastamentos.registrar(motoristaId, dados),
    onSuccess: async () => {
      await invalidar()
      reset()
      setAberto(false)
    },
  })
  const excluir = useMutation({
    mutationFn: (afastamento: Afastamento) => api.afastamentos.excluir(motoristaId, afastamento.id),
    onSuccess: invalidar,
  })

  return (
    <section className="mt-8" aria-labelledby="titulo-afastamentos">
      <div className="flex items-center justify-between gap-3">
        <h2 id="titulo-afastamentos" className="text-xl font-bold">
          Afastamentos
        </h2>
        {!aberto && (
          <Botao variante="secundario" onClick={() => setAberto(true)}>
            Registrar afastamento
          </Botao>
        )}
      </div>

      {aberto && (
        <Superficie className="mt-3 p-4 sm:p-5">
          <form
            noValidate
            className="grid gap-4"
            onSubmit={handleSubmit((v) =>
              registrar.mutate({ tipo: v.tipo, inicio: v.inicio, fim: v.fim, observacao: textoOuNulo(v.observacao) }),
            )}
          >
            <Controller
              control={control}
              name="tipo"
              render={({ field }) => (
                <Opcoes
                  rotulo="Motivo"
                  opcoes={TIPOS.map((t) => ({ valor: t, nome: NOMES_AFASTAMENTO[t] }))}
                  valor={field.value}
                  aoMudar={field.onChange}
                />
              )}
            />
            <div className="grid grid-cols-2 gap-4 sm:max-w-md">
              <Campo rotulo="Primeiro dia" type="date" erro={errors.inicio?.message} {...register('inicio')} />
              <Campo rotulo="Último dia" type="date" erro={errors.fim?.message} {...register('fim')} />
            </div>
            <Campo rotulo="Observação" placeholder="Opcional, obrigatória em Outro motivo" erro={errors.observacao?.message} {...register('observacao')} />
            {registrar.isError && <AvisoDeErro erro={registrar.error} />}
            <div className="flex flex-col-reverse gap-3 sm:flex-row sm:justify-end">
              <Botao variante="secundario" onClick={() => setAberto(false)}>
                Cancelar
              </Botao>
              <Botao type="submit" carregando={registrar.isPending}>
                Registrar
              </Botao>
            </div>
          </form>
        </Superficie>
      )}

      {excluir.isError && <div className="mt-3"><Aviso>{mensagemDeErro(excluir.error)}</Aviso></div>}

      {afastamentos.isPending ? (
        <Carregando />
      ) : afastamentos.isError ? (
        <Aviso>{mensagemDeErro(afastamentos.error)}</Aviso>
      ) : afastamentos.data.length === 0 ? (
        !aberto && (
          <div className="mt-3">
            <Vazio titulo="Nenhum afastamento" texto="Registre férias, atestados, folgas e licenças para tirar o motorista da escala nesses dias." />
          </div>
        )
      ) : (
        <ul className="mt-3 grid gap-2">
          {afastamentos.data.map((afastamento) => (
            <li key={afastamento.id} className="flex items-center gap-3 rounded-lg border border-linha bg-white px-4 py-3">
              <span className="hachura h-10 w-2 shrink-0 rounded-sm ring-1 ring-inset ring-linha-forte" aria-hidden="true" />
              <div className="min-w-0 flex-1">
                <p className="font-semibold">{NOMES_AFASTAMENTO[afastamento.tipo]}</p>
                <p className="text-sm text-grafite-suave">
                  {afastamento.inicio === afastamento.fim
                    ? formatarDiaMes(afastamento.inicio)
                    : `${formatarDiaMes(afastamento.inicio)} a ${formatarDiaMes(afastamento.fim)}`}
                </p>
                {afastamento.observacao && <p className="text-sm text-grafite-suave">{afastamento.observacao}</p>}
              </div>
              <button
                type="button"
                aria-label={`Excluir ${NOMES_AFASTAMENTO[afastamento.tipo].toLowerCase()} de ${formatarDiaMes(afastamento.inicio)}`}
                className="flex size-11 items-center justify-center rounded-lg text-grafite-suave hover:bg-perigo-clara hover:text-perigo"
                onClick={() => {
                  if (window.confirm('Excluir este afastamento? O motorista volta a ficar disponível nesses dias.')) {
                    excluir.mutate(afastamento)
                  }
                }}
              >
                <Trash2 className="size-5" aria-hidden="true" />
              </button>
            </li>
          ))}
        </ul>
      )}
    </section>
  )
}
