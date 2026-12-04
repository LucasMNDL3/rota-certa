import { zodResolver } from '@hookform/resolvers/zod'
import { Controller, useForm } from 'react-hook-form'
import { z } from 'zod'
import { Botao, Campo, Opcoes } from '../../components/ui'
import { LUGARES_MAXIMO_SEM_D, SUGESTAO_POR_TIPO } from '../../lib/cnh'
import { NOMES_COMBUSTIVEL, NOMES_TIPO_VEICULO, UNIDADE_CONSUMO, lerDecimal, paraCampo } from '../../lib/formatar'
import { decimal, textoOuNulo } from '../../lib/validacao'
import type { CategoriaCnhVeiculo, Consumos, TipoCombustivel, TipoVeiculo, Veiculo, VeiculoEntrada } from '../../types/api'

const COMBUSTIVEIS: TipoCombustivel[] = ['GASOLINA', 'ETANOL', 'DIESEL', 'GNV']
const TIPOS: TipoVeiculo[] = ['CARRO', 'CAMINHONETE', 'VAN', 'CAMINHAO', 'GUINCHO']
const CATEGORIAS: CategoriaCnhVeiculo[] = ['B', 'C', 'D', 'E']
const consumo = decimal({ obrigatorio: false, maximo: 100 })

const esquema = z
  .object({
    prefixo: z
      .string()
      .trim()
      .min(1, 'Informe o prefixo, como V-01.')
      .max(20, 'No máximo 20 caracteres.')
      .regex(/^[A-Za-z0-9][A-Za-z0-9 /-]*$/, 'Use letras, números, hífen ou barra, como V-01.'),
    tipo: z.enum(['CARRO', 'CAMINHONETE', 'VAN', 'CAMINHAO', 'GUINCHO']),
    marca: z.string().max(60),
    modelo: z.string().max(60),
    ano: z.string().refine((t) => t === '' || (/^\d{4}$/.test(t) && +t >= 1950 && +t <= 2100), 'Ano inválido.'),
    placa: z.string().max(10),
    lugares: z.string().refine((t) => /^\d{1,2}$/.test(t.trim()) && +t <= 60, 'De 0 a 60 lugares.'),
    categoriaCnh: z.enum(['B', 'C', 'D', 'E']),
    GASOLINA: consumo,
    ETANOL: consumo,
    DIESEL: consumo,
    GNV: consumo,
  })
  .refine((v) => COMBUSTIVEIS.some((c) => v[c].trim() !== ''), {
    path: ['GASOLINA'],
    message: 'Informe o consumo de pelo menos um combustível.',
  })
  .refine((v) => COMBUSTIVEIS.every((c) => v[c].trim() === '' || lerDecimal(v[c]) >= 1), {
    path: ['GASOLINA'],
    message: 'O consumo mínimo é 1 km/l.',
  })
  .refine((v) => Number(v.lugares) <= LUGARES_MAXIMO_SEM_D || ['D', 'E'].includes(v.categoriaCnh), {
    path: ['categoriaCnh'],
    message: `Com mais de ${LUGARES_MAXIMO_SEM_D} lugares para passageiros, a CNH exigida é D ou E.`,
  })

type ValoresForm = z.infer<typeof esquema>

interface Props {
  veiculo?: Veiculo
  enviando?: boolean
  aoEnviar: (dados: VeiculoEntrada) => void
  aoCancelar: () => void
}

export function FormVeiculo({ veiculo, enviando, aoEnviar, aoCancelar }: Props) {
  const tipoInicial = veiculo?.tipo ?? 'CARRO'
  const {
    register,
    control,
    handleSubmit,
    setValue,
    getValues,
    formState: { errors, dirtyFields },
  } = useForm<ValoresForm>({
    resolver: zodResolver(esquema),
    defaultValues: {
      prefixo: veiculo?.prefixo ?? '',
      tipo: tipoInicial,
      marca: veiculo?.marca ?? '',
      modelo: veiculo?.modelo ?? '',
      ano: veiculo?.ano ? String(veiculo.ano) : '',
      placa: veiculo?.placa ?? '',
      lugares: String(veiculo?.lugares ?? SUGESTAO_POR_TIPO[tipoInicial].lugares),
      categoriaCnh: veiculo?.categoriaCnh ?? SUGESTAO_POR_TIPO[tipoInicial].categoriaCnh,
      GASOLINA: paraCampo(veiculo?.consumos.GASOLINA),
      ETANOL: paraCampo(veiculo?.consumos.ETANOL),
      DIESEL: paraCampo(veiculo?.consumos.DIESEL),
      GNV: paraCampo(veiculo?.consumos.GNV),
    },
  })

  /** Num cadastro novo, o tipo sugere lugares e CNH, até o administrador mexer neles. */
  function escolherTipo(tipo: TipoVeiculo) {
    setValue('tipo', tipo)
    if (veiculo) return
    const sugestao = SUGESTAO_POR_TIPO[tipo]
    if (!dirtyFields.lugares) setValue('lugares', String(sugestao.lugares))
    if (!dirtyFields.categoriaCnh) setValue('categoriaCnh', sugestao.categoriaCnh)
  }

  function enviar(valores: ValoresForm) {
    const consumos: Consumos = {}
    for (const combustivel of COMBUSTIVEIS) {
      if (valores[combustivel].trim() !== '') consumos[combustivel] = lerDecimal(valores[combustivel])
    }
    aoEnviar({
      prefixo: valores.prefixo.trim().toUpperCase(),
      tipo: valores.tipo,
      marca: textoOuNulo(valores.marca),
      modelo: textoOuNulo(valores.modelo),
      ano: valores.ano ? Number(valores.ano) : null,
      placa: textoOuNulo(valores.placa),
      lugares: Number(valores.lugares),
      categoriaCnh: valores.categoriaCnh,
      consumos,
    })
  }

  return (
    <form onSubmit={handleSubmit(enviar)} noValidate className="grid gap-5">
      <Controller
        control={control}
        name="tipo"
        render={({ field }) => (
          <Opcoes
            rotulo="Tipo"
            opcoes={TIPOS.map((t) => ({ valor: t, nome: NOMES_TIPO_VEICULO[t] }))}
            valor={field.value}
            aoMudar={escolherTipo}
          />
        )}
      />

      <div className="grid gap-4 sm:grid-cols-[10rem_1fr_1fr]">
        <Campo
          rotulo="Prefixo"
          placeholder="V-01"
          autoCapitalize="characters"
          dica="Como a frota chama o veículo."
          erro={errors.prefixo?.message}
          {...register('prefixo')}
        />
        <Campo rotulo="Marca" placeholder="Opcional" erro={errors.marca?.message} {...register('marca')} />
        <Campo rotulo="Modelo" placeholder="Opcional" erro={errors.modelo?.message} {...register('modelo')} />
      </div>

      <div className="grid grid-cols-2 gap-4 sm:grid-cols-[8rem_10rem_1fr]">
        <Campo rotulo="Ano" inputMode="numeric" placeholder="Opcional" erro={errors.ano?.message} {...register('ano')} />
        <Campo rotulo="Placa" placeholder="Opcional" autoCapitalize="characters" erro={errors.placa?.message} {...register('placa')} />
        <Campo
          rotulo="Lugares para passageiros"
          inputMode="numeric"
          sufixo="além do motorista"
          className="col-span-2 sm:col-span-1"
          erro={errors.lugares?.message}
          {...register('lugares', {
            onChange: () => {
              const lugares = Number(getValues('lugares'))
              if (lugares > LUGARES_MAXIMO_SEM_D && !['D', 'E'].includes(getValues('categoriaCnh'))) {
                setValue('categoriaCnh', 'D', { shouldDirty: true })
              }
            },
          })}
        />
      </div>

      <Controller
        control={control}
        name="categoriaCnh"
        render={({ field }) => (
          <div>
            <Opcoes
              rotulo="CNH exigida"
              opcoes={CATEGORIAS.map((c) => ({ valor: c, nome: c }))}
              valor={field.value}
              aoMudar={(valor) => setValue('categoriaCnh', valor, { shouldDirty: true, shouldValidate: true })}
              erro={errors.categoriaCnh?.message}
            />
            <p className="mt-1.5 text-sm text-asfalto-suave">
              B: até 3.500 kg e 8 passageiros. C: carga acima de 3.500 kg. D: mais de 8 passageiros. E: com reboque.
            </p>
          </div>
        )}
      />

      <fieldset>
        <legend className="font-semibold">Consumo médio</legend>
        <p className="mt-0.5 text-sm text-asfalto-suave">
          Preencha só os combustíveis que o veículo usa. Flex: gasolina e etanol.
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
