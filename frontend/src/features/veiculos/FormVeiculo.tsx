import { zodResolver } from '@hookform/resolvers/zod'
import { Plus, Trash2 } from 'lucide-react'
import {
  Controller,
  useFieldArray,
  useForm,
  useWatch,
  type Control,
  type FieldErrors,
  type UseFormRegister,
} from 'react-hook-form'
import { z } from 'zod'
import { Botao, Campo, Opcoes } from '../../components/ui'
import {
  NOMES_COMBUSTIVEL,
  NOMES_TIPO_VEICULO,
  UNIDADE_CONSUMO,
  formatarCustoPorKm,
  formatarMoeda,
  lerDecimal,
  lerInteiro,
  paraCampo,
} from '../../lib/formatar'
import { decimal, textoOuNulo } from '../../lib/validacao'
import type { Consumos, TipoCombustivel, Veiculo, VeiculoEntrada } from '../../types/api'

const COMBUSTIVEIS: TipoCombustivel[] = ['GASOLINA', 'ETANOL', 'DIESEL', 'GNV']
const consumo = decimal({ obrigatorio: false, maximo: 100 })

const SUGESTOES_DESGASTE = ['Pneus', 'Troca de óleo', 'Relação', 'Revisão', 'Freios', 'Desvalorização']

const itemDesgaste = z.object({
  nome: z.string().trim().min(1, 'Dê um nome ao item.').max(60, 'Use no máximo 60 caracteres.'),
  custo: decimal({ maximo: 1_000_000 }),
  durabilidadeKm: z.string().superRefine((texto, contexto) => {
    const km = lerInteiro(texto)
    if (texto.trim() === '') contexto.addIssue({ code: z.ZodIssueCode.custom, message: 'Preencha este campo.' })
    else if (Number.isNaN(km)) contexto.addIssue({ code: z.ZodIssueCode.custom, message: 'Use km inteiros, como 12.000.' })
    else if (km < 1 || km > 1_000_000) contexto.addIssue({ code: z.ZodIssueCode.custom, message: 'Entre 1 e 1.000.000 km.' })
  }),
})

const esquema = z
  .object({
    apelido: z.string().trim().min(1, 'Dê um nome para reconhecer o veículo.').max(60),
    tipo: z.enum(['MOTO', 'CARRO']),
    marca: z.string().max(60),
    modelo: z.string().max(60),
    ano: z.string().refine((t) => t === '' || (/^\d{4}$/.test(t) && +t >= 1950 && +t <= 2100), 'Ano inválido.'),
    placa: z.string().max(10),
    GASOLINA: consumo,
    ETANOL: consumo,
    DIESEL: consumo,
    GNV: consumo,
    itensDesgaste: z.array(itemDesgaste).max(20, 'Cadastre no máximo 20 itens.'),
  })
  .refine((v) => COMBUSTIVEIS.some((c) => v[c].trim() !== ''), {
    path: ['GASOLINA'],
    message: 'Informe o consumo de pelo menos um combustível.',
  })
  .refine((v) => COMBUSTIVEIS.every((c) => v[c].trim() === '' || lerDecimal(v[c]) >= 1), {
    path: ['GASOLINA'],
    message: 'O consumo mínimo é 1 km/l.',
  })

type ValoresForm = z.infer<typeof esquema>

interface Props {
  veiculo?: Veiculo
  enviando?: boolean
  aoEnviar: (dados: VeiculoEntrada) => void
  aoCancelar: () => void
}

export function FormVeiculo({ veiculo, enviando, aoEnviar, aoCancelar }: Props) {
  const {
    register,
    control,
    handleSubmit,
    formState: { errors },
  } = useForm<ValoresForm>({
    resolver: zodResolver(esquema),
    defaultValues: {
      apelido: veiculo?.apelido ?? '',
      tipo: veiculo?.tipo ?? 'MOTO',
      marca: veiculo?.marca ?? '',
      modelo: veiculo?.modelo ?? '',
      ano: veiculo?.ano ? String(veiculo.ano) : '',
      placa: veiculo?.placa ?? '',
      GASOLINA: paraCampo(veiculo?.consumos.GASOLINA),
      ETANOL: paraCampo(veiculo?.consumos.ETANOL),
      DIESEL: paraCampo(veiculo?.consumos.DIESEL),
      GNV: paraCampo(veiculo?.consumos.GNV),
      itensDesgaste: (veiculo?.itensDesgaste ?? []).map((item) => ({
        nome: item.nome,
        custo: paraCampo(item.custo),
        durabilidadeKm: String(item.durabilidadeKm),
      })),
    },
  })

  function enviar(valores: ValoresForm) {
    const consumos: Consumos = {}
    for (const combustivel of COMBUSTIVEIS) {
      if (valores[combustivel].trim() !== '') consumos[combustivel] = lerDecimal(valores[combustivel])
    }
    aoEnviar({
      apelido: valores.apelido.trim(),
      tipo: valores.tipo,
      marca: textoOuNulo(valores.marca),
      modelo: textoOuNulo(valores.modelo),
      ano: valores.ano ? Number(valores.ano) : null,
      placa: textoOuNulo(valores.placa),
      consumos,
      itensDesgaste: valores.itensDesgaste.map((item) => ({
        nome: item.nome.trim(),
        custo: lerDecimal(item.custo),
        durabilidadeKm: lerInteiro(item.durabilidadeKm),
      })),
    })
  }

  return (
    <form onSubmit={handleSubmit(enviar)} noValidate className="grid gap-5">
      <div className="grid gap-5 sm:grid-cols-[1fr_auto]">
        <Campo rotulo="Apelido" placeholder="Ex.: Titan vermelha" erro={errors.apelido?.message} {...register('apelido')} />
        <Controller
          control={control}
          name="tipo"
          render={({ field }) => (
            <Opcoes
              rotulo="Tipo"
              opcoes={(['MOTO', 'CARRO'] as const).map((t) => ({ valor: t, nome: NOMES_TIPO_VEICULO[t] }))}
              valor={field.value}
              aoMudar={field.onChange}
            />
          )}
        />
      </div>

      <div className="grid grid-cols-2 gap-4 sm:grid-cols-4">
        <Campo rotulo="Marca" placeholder="Opcional" erro={errors.marca?.message} {...register('marca')} />
        <Campo rotulo="Modelo" placeholder="Opcional" erro={errors.modelo?.message} {...register('modelo')} />
        <Campo rotulo="Ano" inputMode="numeric" placeholder="Opcional" erro={errors.ano?.message} {...register('ano')} />
        <Campo rotulo="Placa" placeholder="Opcional" autoCapitalize="characters" erro={errors.placa?.message} {...register('placa')} />
      </div>

      <fieldset>
        <legend className="font-semibold">Consumo médio</legend>
        <p className="mt-0.5 text-sm text-asfalto-suave">
          Preencha só os combustíveis que o veículo usa. Carro flex: gasolina e etanol.
        </p>
        <div className="mt-3 grid grid-cols-2 gap-4 sm:grid-cols-4">
          {COMBUSTIVEIS.map((combustivel) => (
            <Campo
              key={combustivel}
              rotulo={NOMES_COMBUSTIVEL[combustivel]}
              inputMode="decimal"
              sufixo={UNIDADE_CONSUMO[combustivel]}
              erro={errors[combustivel]?.message}
              {...register(combustivel)}
            />
          ))}
        </div>
      </fieldset>

      <SecaoDesgaste control={control} register={register} errors={errors} />

      <div className="flex flex-col-reverse gap-3 sm:flex-row sm:justify-end">
        <Botao variante="secundario" onClick={aoCancelar}>
          Cancelar
        </Botao>
        <Botao type="submit" carregando={enviando}>
          {veiculo ? 'Salvar alterações' : 'Cadastrar veículo'}
        </Botao>
      </div>
    </form>
  )
}

/** Custo por km de um item enquanto o usuário digita; nulo se ainda estiver incompleto. */
function custoPorKmDigitado(item: { custo: string; durabilidadeKm: string } | undefined): number | null {
  if (!item) return null
  const custo = lerDecimal(item.custo)
  const km = lerInteiro(item.durabilidadeKm)
  return custo > 0 && km > 0 ? custo / km : null
}

/**
 * Itens que se desgastam com o uso (RF16). A média por km mostrada aqui é só uma prévia
 * do que foi digitado; o valor oficial é calculado pelo backend ao salvar (RN16).
 */
function SecaoDesgaste({
  control,
  register,
  errors,
}: {
  control: Control<ValoresForm>
  register: UseFormRegister<ValoresForm>
  errors: FieldErrors<ValoresForm>
}) {
  const { fields, append, remove } = useFieldArray({ control, name: 'itensDesgaste' })
  const itens = useWatch({ control, name: 'itensDesgaste' }) ?? []
  const total = itens.reduce((soma, item) => soma + (custoPorKmDigitado(item) ?? 0), 0)
  const nomesUsados = new Set(itens.map((item) => item.nome.trim()))
  const sugestoes = SUGESTOES_DESGASTE.filter((nome) => !nomesUsados.has(nome))

  return (
    <fieldset>
      <legend className="font-semibold">Desgaste do veículo</legend>
      <p className="mt-0.5 text-sm text-asfalto-suave">
        Informe quanto custa cada item e a cada quantos km você troca. O RotaCerta transforma tudo num custo por km e
        soma em cada corrida, junto com o combustível.
      </p>

      {fields.length > 0 && (
        <ul className="mt-3 grid gap-3">
          {fields.map((campo, indice) => {
            const porKm = custoPorKmDigitado(itens[indice])
            const erroItem = errors.itensDesgaste?.[indice]
            return (
              <li key={campo.id} className="grid gap-3 rounded-lg border border-linha p-3">
                <div className="flex items-start gap-2">
                  <Campo
                    rotulo="Item"
                    className="flex-1"
                    erro={erroItem?.nome?.message}
                    {...register(`itensDesgaste.${indice}.nome`)}
                  />
                  <button
                    type="button"
                    onClick={() => remove(indice)}
                    aria-label={`Remover ${itens[indice]?.nome || 'item'}`}
                    className="mt-7 flex size-12 shrink-0 items-center justify-center rounded-lg text-asfalto-suave hover:bg-prejuizo-claro hover:text-prejuizo"
                  >
                    <Trash2 className="size-5" aria-hidden="true" />
                  </button>
                </div>
                <div className="grid grid-cols-2 gap-3">
                  <Campo
                    rotulo="Custo para repor"
                    prefixo="R$"
                    inputMode="decimal"
                    placeholder="450,00"
                    erro={erroItem?.custo?.message}
                    {...register(`itensDesgaste.${indice}.custo`)}
                  />
                  <Campo
                    rotulo="Troca a cada"
                    sufixo="km"
                    inputMode="numeric"
                    placeholder="12.000"
                    erro={erroItem?.durabilidadeKm?.message}
                    {...register(`itensDesgaste.${indice}.durabilidadeKm`)}
                  />
                </div>
                <p className="text-sm text-asfalto-suave">
                  {porKm != null ? `Custa ${formatarCustoPorKm(porKm)} rodado.` : 'Preencha o custo e os km para ver quanto custa por km.'}
                </p>
                {itens[indice]?.nome.trim() === 'Desvalorização' && (
                  <p className="text-sm text-asfalto-suave">
                    Quanto o veículo perde de valor até você trocar de veículo. Ex.: comprou por R$ 15.000 e espera vender
                    por R$ 12.000 depois de 30.000 km: R$ 3.000 a cada 30.000 km.
                  </p>
                )}
              </li>
            )
          })}
        </ul>
      )}

      <div className="mt-3 flex flex-wrap gap-2">
        {sugestoes.map((nome) => (
          <button
            key={nome}
            type="button"
            onClick={() => append({ nome, custo: '', durabilidadeKm: '' })}
            className="flex min-h-11 items-center gap-1.5 rounded-full border border-dashed border-asfalto-suave/50 bg-white px-4 text-sm font-semibold hover:border-asfalto-suave"
          >
            <Plus className="size-4" aria-hidden="true" />
            {nome}
          </button>
        ))}
        <button
          type="button"
          onClick={() => append({ nome: '', custo: '', durabilidadeKm: '' })}
          className="flex min-h-11 items-center gap-1.5 rounded-full border border-dashed border-asfalto-suave/50 bg-white px-4 text-sm font-semibold hover:border-asfalto-suave"
        >
          <Plus className="size-4" aria-hidden="true" />
          Outro item
        </button>
      </div>
      {errors.itensDesgaste?.message && <p className="mt-1.5 text-sm text-prejuizo">{errors.itensDesgaste.message}</p>}

      {fields.length > 0 && total > 0 && (
        <div className="mt-4 rounded-lg bg-faixa-clara px-4 py-3" aria-live="polite">
          <p className="font-bold">Desgaste estimado: {formatarCustoPorKm(total)}</p>
          <p className="text-sm text-asfalto-suave">Numa corrida de 10 km, o desgaste soma {formatarMoeda(total * 10)} ao custo.</p>
        </div>
      )}
    </fieldset>
  )
}

