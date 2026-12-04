import { zodResolver } from '@hookform/resolvers/zod'
import { useMutation, useQueryClient } from '@tanstack/react-query'
import { Plus, Trash2 } from 'lucide-react'
import { useState } from 'react'
import { Controller, useForm } from 'react-hook-form'
import { z } from 'zod'
import { mensagemDeErro } from '../../api/cliente'
import { api, chaves } from '../../api/endpoints'
import { Aviso, Botao, Campo, Opcoes, Superficie } from '../../components/ui'
import { NOMES_CATEGORIA, formatarMoeda, lerDecimal } from '../../lib/formatar'
import { decimal, textoOuNulo } from '../../lib/validacao'
import type { CategoriaDespesa, Despesa } from '../../types/api'

const CATEGORIAS: CategoriaDespesa[] = [
  'ALIMENTACAO',
  'HOSPEDAGEM',
  'PEDAGIO',
  'ESTACIONAMENTO',
  'MANUTENCAO',
  'LAVAGEM',
  'OUTROS',
]

const esquema = z
  .object({
    categoria: z.enum(['ALIMENTACAO', 'HOSPEDAGEM', 'PEDAGIO', 'ESTACIONAMENTO', 'MANUTENCAO', 'LAVAGEM', 'OUTROS']),
    descricao: z.string().max(200),
    valor: decimal({ maximo: 100_000 }),
  })
  .refine((v) => v.categoria !== 'OUTROS' || v.descricao.trim() !== '', {
    path: ['descricao'],
    message: 'Descreva a despesa.',
  })

type ValoresForm = z.infer<typeof esquema>

/**
 * Gastos da viagem além do combustível (RF12). Não existe "abastecimento":
 * o combustível já é estimado pela distância, e contar os dois duplicaria o gasto.
 */
export function SecaoDespesas({ viagemId, despesas }: { viagemId: string; despesas: Despesa[] }) {
  const queryClient = useQueryClient()
  const [aberto, setAberto] = useState(false)

  const {
    register,
    control,
    handleSubmit,
    reset,
    formState: { errors },
  } = useForm<ValoresForm>({
    resolver: zodResolver(esquema),
    defaultValues: { categoria: 'ALIMENTACAO', descricao: '', valor: '' },
  })

  const atualizar = () =>
    Promise.all([
      queryClient.invalidateQueries({ queryKey: chaves.viagem(viagemId) }),
      queryClient.invalidateQueries({ queryKey: chaves.todasViagens }),
      queryClient.invalidateQueries({ queryKey: chaves.todosPeriodos }),
    ])

  const registrar = useMutation({
    mutationFn: (v: ValoresForm) =>
      api.despesas.registrar(viagemId, { categoria: v.categoria, descricao: textoOuNulo(v.descricao), valor: lerDecimal(v.valor) }),
    onSuccess: async () => {
      await atualizar()
      reset()
      setAberto(false)
    },
  })
  const excluir = useMutation({
    mutationFn: (despesa: Despesa) => api.despesas.excluir(viagemId, despesa.id),
    onSuccess: atualizar,
  })

  return (
    <section aria-labelledby="titulo-despesas">
      <div className="flex items-center justify-between gap-3">
        <h2 id="titulo-despesas" className="text-xl font-bold">
          Despesas
        </h2>
        {!aberto && (
          <Botao variante="secundario" icone={<Plus className="size-4" aria-hidden="true" />} onClick={() => setAberto(true)}>
            Lançar despesa
          </Botao>
        )}
      </div>

      {aberto && (
        <Superficie className="mt-3 p-4">
          <form noValidate className="grid gap-4" onSubmit={handleSubmit((v) => registrar.mutate(v))}>
            <Controller
              control={control}
              name="categoria"
              render={({ field }) => (
                <Opcoes
                  rotulo="Categoria"
                  opcoes={CATEGORIAS.map((c) => ({ valor: c, nome: NOMES_CATEGORIA[c] }))}
                  valor={field.value}
                  aoMudar={field.onChange}
                />
              )}
            />
            <div className="grid gap-4 sm:grid-cols-[1fr_10rem]">
              <Campo rotulo="Descrição" placeholder="Opcional" erro={errors.descricao?.message} {...register('descricao')} />
              <Campo rotulo="Valor" prefixo="R$" inputMode="decimal" erro={errors.valor?.message} {...register('valor')} />
            </div>
            {registrar.isError && <Aviso>{mensagemDeErro(registrar.error)}</Aviso>}
            <div className="flex flex-col-reverse gap-3 sm:flex-row sm:justify-end">
              <Botao variante="secundario" onClick={() => setAberto(false)}>
                Cancelar
              </Botao>
              <Botao type="submit" carregando={registrar.isPending}>
                Lançar
              </Botao>
            </div>
          </form>
        </Superficie>
      )}

      {excluir.isError && <div className="mt-3"><Aviso>{mensagemDeErro(excluir.error)}</Aviso></div>}

      {despesas.length === 0 ? (
        !aberto && <p className="mt-2 text-asfalto-suave">Nenhuma despesa lançada. Alimentação, pedágio e hospedagem entram aqui.</p>
      ) : (
        <ul className="mt-3 divide-y divide-linha rounded-xl border border-linha bg-white">
          {despesas.map((despesa) => (
            <li key={despesa.id} className="flex items-center gap-3 px-4 py-2.5">
              <div className="min-w-0 flex-1">
                <p className="font-semibold">{NOMES_CATEGORIA[despesa.categoria]}</p>
                {despesa.descricao && <p className="truncate text-sm text-asfalto-suave">{despesa.descricao}</p>}
              </div>
              <span className="font-semibold">{formatarMoeda(despesa.valor)}</span>
              <button
                type="button"
                aria-label={`Excluir despesa de ${NOMES_CATEGORIA[despesa.categoria].toLowerCase()}`}
                className="flex size-11 items-center justify-center rounded-lg text-asfalto-suave hover:bg-prejuizo-claro hover:text-prejuizo"
                onClick={() => window.confirm('Excluir esta despesa?') && excluir.mutate(despesa)}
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
