import { zodResolver } from '@hookform/resolvers/zod'
import { useMutation, useQueryClient } from '@tanstack/react-query'
import { Plus, Trash2 } from 'lucide-react'
import { useState } from 'react'
import { Controller, useForm } from 'react-hook-form'
import { z } from 'zod'
import { mensagemDeErro } from '../../api/cliente'
import { api, chaves } from '../../api/endpoints'
import { Aviso, Botao, Campo, Opcoes } from '../../components/ui'
import { NOMES_CATEGORIA, formatarMoeda, lerDecimal } from '../../lib/formatar'
import { decimal, textoOuNulo } from '../../lib/validacao'
import type { CategoriaDespesa, Despesa } from '../../types/api'

const CATEGORIAS = Object.keys(NOMES_CATEGORIA) as CategoriaDespesa[]

const esquema = z
  .object({
    categoria: z.enum(['ALIMENTACAO', 'MANUTENCAO', 'PEDAGIO', 'ESTACIONAMENTO', 'LAVAGEM', 'CELULAR_INTERNET', 'OUTROS'], {
      message: 'Escolha a categoria.',
    }),
    valor: decimal({ maximo: 100_000 }),
    descricao: z.string().max(200),
  })
  .refine((d) => d.categoria !== 'OUTROS' || d.descricao.trim() !== '', {
    path: ['descricao'],
    message: 'Descreva a despesa quando a categoria for Outros.',
  })

type ValoresForm = z.infer<typeof esquema>

/** Gastos da jornada além do combustível (RF11). */
export function SecaoDespesas({ jornadaId, despesas }: { jornadaId: string; despesas: Despesa[] }) {
  const queryClient = useQueryClient()
  const [adicionando, setAdicionando] = useState(false)

  const atualizarTudo = () =>
    Promise.all([
      queryClient.invalidateQueries({ queryKey: chaves.despesas(jornadaId) }),
      queryClient.invalidateQueries({ queryKey: chaves.resumoJornada(jornadaId) }),
      queryClient.invalidateQueries({ queryKey: chaves.todosPeriodos }),
    ])

  const excluir = useMutation({
    mutationFn: (id: string) => api.despesas.excluir(jornadaId, id),
    onSuccess: atualizarTudo,
  })

  return (
    <section aria-labelledby="titulo-despesas" className="mt-8">
      <div className="flex items-center justify-between gap-3">
        <h2 id="titulo-despesas" className="text-xl font-bold">
          Outras despesas
        </h2>
        {!adicionando && (
          <Botao variante="secundario" icone={<Plus className="size-4" aria-hidden="true" />} onClick={() => setAdicionando(true)}>
            Adicionar
          </Botao>
        )}
      </div>

      {adicionando && (
        <FormDespesa
          jornadaId={jornadaId}
          aoSalvar={async () => {
            await atualizarTudo()
            setAdicionando(false)
          }}
          aoCancelar={() => setAdicionando(false)}
        />
      )}

      {despesas.length === 0 && !adicionando ? (
        <p className="mt-3 text-asfalto-suave">Almoço, pedágio, estacionamento: tudo o que não é combustível entra aqui.</p>
      ) : (
        despesas.length > 0 && (
          <ul className="mt-3 divide-y divide-linha rounded-xl border border-linha bg-white">
            {despesas.map((despesa) => (
              <li key={despesa.id} className="flex items-center gap-3 py-2 pl-4 pr-2">
                <div className="min-w-0 flex-1">
                  <p className="font-semibold">{NOMES_CATEGORIA[despesa.categoria]}</p>
                  {despesa.descricao && <p className="truncate text-sm text-asfalto-suave">{despesa.descricao}</p>}
                </div>
                <span className="font-bold text-prejuizo">−{formatarMoeda(despesa.valor)}</span>
                <button
                  type="button"
                  aria-label={`Excluir despesa de ${NOMES_CATEGORIA[despesa.categoria]}`}
                  onClick={() => {
                    if (window.confirm('Excluir esta despesa?')) excluir.mutate(despesa.id)
                  }}
                  className="flex size-11 items-center justify-center rounded-lg text-asfalto-suave hover:bg-prejuizo-claro hover:text-prejuizo"
                >
                  <Trash2 className="size-4" aria-hidden="true" />
                </button>
              </li>
            ))}
          </ul>
        )
      )}
      {excluir.isError && <Aviso>{mensagemDeErro(excluir.error)}</Aviso>}
    </section>
  )
}

function FormDespesa({
  jornadaId,
  aoSalvar,
  aoCancelar,
}: {
  jornadaId: string
  aoSalvar: () => Promise<void>
  aoCancelar: () => void
}) {
  const {
    control,
    register,
    handleSubmit,
    formState: { errors },
  } = useForm<ValoresForm>({
    resolver: zodResolver(esquema),
    defaultValues: { categoria: 'ALIMENTACAO', valor: '', descricao: '' },
  })

  const registrar = useMutation({
    mutationFn: (valores: ValoresForm) =>
      api.despesas.registrar(jornadaId, {
        categoria: valores.categoria,
        valor: lerDecimal(valores.valor),
        descricao: textoOuNulo(valores.descricao),
      }),
    onSuccess: aoSalvar,
  })

  return (
    <form
      onSubmit={handleSubmit((v) => registrar.mutate(v))}
      noValidate
      className="mt-3 grid gap-4 rounded-xl border border-linha bg-white p-4"
    >
      <Controller
        control={control}
        name="categoria"
        render={({ field, fieldState }) => (
          <Opcoes
            rotulo="Categoria"
            opcoes={CATEGORIAS.map((c) => ({ valor: c, nome: NOMES_CATEGORIA[c] }))}
            valor={field.value}
            aoMudar={field.onChange}
            erro={fieldState.error?.message}
          />
        )}
      />
      <div className="grid gap-4 sm:grid-cols-[10rem_1fr]">
        <Campo rotulo="Valor" prefixo="R$" inputMode="decimal" erro={errors.valor?.message} {...register('valor')} />
        <Campo rotulo="Descrição" placeholder="Opcional" erro={errors.descricao?.message} {...register('descricao')} />
      </div>
      {registrar.isError && <Aviso>{mensagemDeErro(registrar.error)}</Aviso>}
      <div className="flex flex-col-reverse gap-3 sm:flex-row sm:justify-end">
        <Botao variante="secundario" onClick={aoCancelar}>
          Cancelar
        </Botao>
        <Botao type="submit" carregando={registrar.isPending}>
          Adicionar despesa
        </Botao>
      </div>
    </form>
  )
}
