import { zodResolver } from '@hookform/resolvers/zod'
import { Controller, useForm } from 'react-hook-form'
import { z } from 'zod'
import { Botao, Campo, Opcoes } from '../../components/ui'
import { NOMES_COMBUSTIVEL, NOMES_TIPO_VEICULO, UNIDADE_CONSUMO, lerDecimal, paraCampo } from '../../lib/formatar'
import { decimal, textoOuNulo } from '../../lib/validacao'
import type { Consumos, TipoCombustivel, Veiculo, VeiculoEntrada } from '../../types/api'

const COMBUSTIVEIS: TipoCombustivel[] = ['GASOLINA', 'ETANOL', 'DIESEL', 'GNV']
const consumo = decimal({ obrigatorio: false, maximo: 100 })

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
