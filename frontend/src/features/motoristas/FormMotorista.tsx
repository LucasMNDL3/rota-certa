import { zodResolver } from '@hookform/resolvers/zod'
import { Controller, useForm } from 'react-hook-form'
import { z } from 'zod'
import { Botao, Campo, Opcoes } from '../../components/ui'
import { textoOuNulo } from '../../lib/validacao'
import type { CategoriaCnh, Motorista, MotoristaEntrada } from '../../types/api'

const CATEGORIAS: CategoriaCnh[] = ['B', 'C', 'D', 'E', 'AB', 'AC', 'AD', 'AE', 'A']

const esquema = z.object({
  nome: z.string().trim().min(1, 'Informe o nome do motorista.').max(120),
  telefone: z.string().max(20),
  categoriaCnh: z.enum(['A', 'B', 'C', 'D', 'E', 'AB', 'AC', 'AD', 'AE']),
  validadeCnh: z.string().regex(/^\d{4}-\d{2}-\d{2}$/, 'Informe a validade da CNH.'),
})

type ValoresForm = z.infer<typeof esquema>

interface Props {
  motorista?: Motorista
  enviando?: boolean
  aoEnviar: (dados: MotoristaEntrada) => void
  aoCancelar: () => void
}

export function FormMotorista({ motorista, enviando, aoEnviar, aoCancelar }: Props) {
  const {
    register,
    control,
    handleSubmit,
    formState: { errors },
  } = useForm<ValoresForm>({
    resolver: zodResolver(esquema),
    defaultValues: {
      nome: motorista?.nome ?? '',
      telefone: motorista?.telefone ?? '',
      categoriaCnh: motorista?.categoriaCnh ?? 'B',
      validadeCnh: motorista?.validadeCnh ?? '',
    },
  })

  return (
    <form
      onSubmit={handleSubmit((v) =>
        aoEnviar({ nome: v.nome.trim(), telefone: textoOuNulo(v.telefone), categoriaCnh: v.categoriaCnh, validadeCnh: v.validadeCnh }),
      )}
      noValidate
      className="grid gap-5"
    >
      <div className="grid gap-4 sm:grid-cols-[1fr_14rem]">
        <Campo rotulo="Nome" autoComplete="off" erro={errors.nome?.message} {...register('nome')} />
        <Campo rotulo="Telefone" type="tel" placeholder="Opcional" erro={errors.telefone?.message} {...register('telefone')} />
      </div>
      <Controller
        control={control}
        name="categoriaCnh"
        render={({ field }) => (
          <Opcoes
            rotulo="Categoria da CNH"
            opcoes={CATEGORIAS.map((c) => ({ valor: c, nome: c }))}
            valor={field.value}
            aoMudar={field.onChange}
            erro={errors.categoriaCnh?.message}
          />
        )}
      />
      <Campo
        rotulo="Validade da CNH"
        type="date"
        className="max-w-[14rem]"
        dica="Motorista com CNH vencida não entra em viagem."
        erro={errors.validadeCnh?.message}
        {...register('validadeCnh')}
      />
      <div className="flex flex-col-reverse gap-3 sm:flex-row sm:justify-end">
        <Botao variante="secundario" onClick={aoCancelar}>
          Cancelar
        </Botao>
        <Botao type="submit" carregando={enviando}>
          {motorista ? 'Salvar alterações' : 'Cadastrar motorista'}
        </Botao>
      </div>
    </form>
  )
}
