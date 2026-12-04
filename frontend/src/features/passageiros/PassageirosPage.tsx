import { zodResolver } from '@hookform/resolvers/zod'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { Plus, Search } from 'lucide-react'
import { useMemo, useState } from 'react'
import { useForm } from 'react-hook-form'
import { z } from 'zod'
import { mensagemDeErro } from '../../api/cliente'
import { api, chaves } from '../../api/endpoints'
import { Aviso, Botao, CabecalhoDePagina, Campo, Carregando, Selo, Superficie, Vazio } from '../../components/ui'
import { normalizarBusca } from '../../lib/texto'
import { textoOuNulo } from '../../lib/validacao'
import type { Passageiro, PassageiroEntrada } from '../../types/api'

type Edicao = { modo: 'novo' } | { modo: 'editar'; passageiro: Passageiro } | null

export function PassageirosPage() {
  const queryClient = useQueryClient()
  const [edicao, setEdicao] = useState<Edicao>(null)
  const [mostrarInativos, setMostrarInativos] = useState(false)
  const [busca, setBusca] = useState('')

  const passageiros = useQuery({
    queryKey: chaves.passageiros(mostrarInativos),
    queryFn: () => api.passageiros.listar(mostrarInativos),
  })

  const invalidar = () => queryClient.invalidateQueries({ queryKey: chaves.todosPassageiros })

  const salvar = useMutation({
    mutationFn: (dados: PassageiroEntrada) =>
      edicao?.modo === 'editar' ? api.passageiros.atualizar(edicao.passageiro.id, dados) : api.passageiros.cadastrar(dados),
    onSuccess: async () => {
      await invalidar()
      setEdicao(null)
    },
  })
  const alternarAtivo = useMutation({
    mutationFn: async (passageiro: Passageiro) => {
      if (passageiro.ativo) await api.passageiros.desativar(passageiro.id)
      else await api.passageiros.reativar(passageiro.id)
    },
    onSuccess: invalidar,
  })

  const filtrados = useMemo(() => {
    const termo = normalizarBusca(busca)
    return (passageiros.data ?? []).filter(
      (p) => !termo || normalizarBusca(p.nome).includes(termo) || (p.documento ?? '').toLowerCase().includes(termo),
    )
  }, [passageiros.data, busca])

  return (
    <div>
      <CabecalhoDePagina
        titulo="Passageiros"
        descricao="Pessoas transportadas. Cadastradas uma vez, escolhidas em cada viagem."
        acoes={
          !edicao && (
            <Botao variante="secundario" icone={<Plus className="size-4" aria-hidden="true" />} onClick={() => setEdicao({ modo: 'novo' })}>
              Cadastrar
            </Botao>
          )
        }
      />

      {edicao && (
        <Superficie className="mt-4 max-w-3xl p-4 sm:p-6">
          <p className="mb-4 text-lg font-bold">{edicao.modo === 'novo' ? 'Novo passageiro' : `Editar ${edicao.passageiro.nome}`}</p>
          <FormPassageiro
            key={edicao.modo === 'editar' ? edicao.passageiro.id : 'novo'}
            passageiro={edicao.modo === 'editar' ? edicao.passageiro : undefined}
            enviando={salvar.isPending}
            aoEnviar={(dados) => salvar.mutate(dados)}
            aoCancelar={() => setEdicao(null)}
          />
          {salvar.isError && (
            <div className="mt-4">
              <Aviso>{mensagemDeErro(salvar.error)}</Aviso>
            </div>
          )}
        </Superficie>
      )}

      <div className="mt-5 flex flex-wrap items-center gap-4">
        <label className="flex min-h-12 w-full max-w-sm items-center rounded-lg border border-linha bg-white focus-within:border-placa focus-within:ring-2 focus-within:ring-placa/20">
          <Search className="ml-3 size-5 shrink-0 text-asfalto-suave" aria-hidden="true" />
          <span className="sr-only">Buscar passageiro</span>
          <input
            type="search"
            value={busca}
            onChange={(evento) => setBusca(evento.target.value)}
            placeholder="Buscar por nome ou documento"
            className="h-12 w-full min-w-0 bg-transparent px-2.5 text-base outline-none placeholder:text-asfalto-suave/60"
          />
        </label>
        <label className="flex min-h-11 cursor-pointer items-center gap-2 text-sm font-semibold text-asfalto-suave">
          <input
            type="checkbox"
            checked={mostrarInativos}
            onChange={(evento) => setMostrarInativos(evento.target.checked)}
            className="size-5 accent-placa"
          />
          Mostrar desativados
        </label>
      </div>

      {alternarAtivo.isError && <div className="mt-3"><Aviso>{mensagemDeErro(alternarAtivo.error)}</Aviso></div>}

      {passageiros.isPending ? (
        <Carregando />
      ) : passageiros.isError ? (
        <Aviso>{mensagemDeErro(passageiros.error)}</Aviso>
      ) : passageiros.data.length === 0 ? (
        !edicao && (
          <div className="mt-4">
            <Vazio
              titulo="Nenhum passageiro cadastrado"
              texto="Cadastre quem viaja com a frota. O sistema impede a mesma pessoa em duas viagens no mesmo horário."
              acao={<Botao onClick={() => setEdicao({ modo: 'novo' })}>Cadastrar passageiro</Botao>}
            />
          </div>
        )
      ) : filtrados.length === 0 ? (
        <p className="mt-6 text-asfalto-suave">Ninguém encontrado para "{busca}".</p>
      ) : (
        <Superficie className="mt-4 overflow-hidden">
          <ul className="divide-y divide-linha">
            {filtrados.map((passageiro) => (
              <li key={passageiro.id} className={`flex flex-wrap items-center gap-3 px-4 py-3 ${passageiro.ativo ? '' : 'opacity-70'}`}>
                <div className="min-w-0 flex-1">
                  <p className="font-semibold">{passageiro.nome}</p>
                  <p className="flex flex-wrap gap-x-3 text-sm text-asfalto-suave">
                    {passageiro.documento && <span>Doc. {passageiro.documento}</span>}
                    {passageiro.telefone && <span>{passageiro.telefone}</span>}
                    {!passageiro.documento && !passageiro.telefone && <span>Sem documento e telefone</span>}
                  </p>
                </div>
                {!passageiro.ativo && <Selo tom="prejuizo">Desativado</Selo>}
                <div className="flex gap-1">
                  <Botao variante="discreto" className="min-h-10 px-3" onClick={() => setEdicao({ modo: 'editar', passageiro })}>
                    Editar
                  </Botao>
                  <Botao
                    variante="discreto"
                    className="min-h-10 px-3"
                    onClick={() => {
                      const pergunta = passageiro.ativo
                        ? `Desativar ${passageiro.nome}? Ele sai das opções, mas as viagens antigas continuam no histórico.`
                        : `Reativar ${passageiro.nome}?`
                      if (window.confirm(pergunta)) alternarAtivo.mutate(passageiro)
                    }}
                  >
                    {passageiro.ativo ? 'Desativar' : 'Reativar'}
                  </Botao>
                </div>
              </li>
            ))}
          </ul>
        </Superficie>
      )}
    </div>
  )
}

const esquema = z.object({
  nome: z.string().trim().min(1, 'Informe o nome.').max(120),
  documento: z.string().max(30),
  telefone: z.string().max(20),
})

type ValoresForm = z.infer<typeof esquema>

export function FormPassageiro({
  passageiro,
  enviando,
  aoEnviar,
  aoCancelar,
}: {
  passageiro?: Passageiro
  enviando?: boolean
  aoEnviar: (dados: PassageiroEntrada) => void
  aoCancelar: () => void
}) {
  const {
    register,
    handleSubmit,
    formState: { errors },
  } = useForm<ValoresForm>({
    resolver: zodResolver(esquema),
    defaultValues: {
      nome: passageiro?.nome ?? '',
      documento: passageiro?.documento ?? '',
      telefone: passageiro?.telefone ?? '',
    },
  })

  return (
    <form
      noValidate
      className="grid gap-4"
      onSubmit={handleSubmit((v) =>
        aoEnviar({ nome: v.nome.trim(), documento: textoOuNulo(v.documento), telefone: textoOuNulo(v.telefone) }),
      )}
    >
      <Campo rotulo="Nome" autoComplete="off" erro={errors.nome?.message} {...register('nome')} />
      <div className="grid gap-4 sm:grid-cols-2">
        <Campo
          rotulo="Documento"
          placeholder="CPF ou RG, opcional"
          dica="Não pode repetir entre passageiros."
          erro={errors.documento?.message}
          {...register('documento')}
        />
        <Campo rotulo="Telefone" type="tel" placeholder="Opcional" erro={errors.telefone?.message} {...register('telefone')} />
      </div>
      <div className="flex flex-col-reverse gap-3 sm:flex-row sm:justify-end">
        <Botao variante="secundario" onClick={aoCancelar}>
          Cancelar
        </Botao>
        <Botao type="submit" carregando={enviando}>
          {passageiro ? 'Salvar alterações' : 'Cadastrar passageiro'}
        </Botao>
      </div>
    </form>
  )
}
