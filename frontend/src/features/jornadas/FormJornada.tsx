import { zodResolver } from '@hookform/resolvers/zod'
import { useEffect } from 'react'
import { Controller, useForm } from 'react-hook-form'
import { z } from 'zod'
import { Botao, Campo, Opcoes, Selecao } from '../../components/ui'
import { NOMES_COMBUSTIVEL, lerDecimal, paraCampo } from '../../lib/formatar'
import { decimal, textoOuNulo } from '../../lib/validacao'
import type { JornadaEntrada, TipoCombustivel, Veiculo } from '../../types/api'

const COMBUSTIVEIS: TipoCombustivel[] = ['GASOLINA', 'ETANOL', 'DIESEL', 'GNV']

const esquema = z.object({
  data: z.string().min(1, 'Informe a data.'),
  veiculoPadraoId: z.string(),
  combustivel: z.enum(['GASOLINA', 'ETANOL', 'DIESEL', 'GNV'], { message: 'Escolha o combustível.' }),
  precoLitro: decimal({ maximo: 50 }),
  observacao: z.string().max(500, 'Use no máximo 500 caracteres.'),
})

type ValoresForm = z.infer<typeof esquema>

export interface PadraoJornada {
  data: string
  veiculoPadraoId?: string | null
  combustivel?: TipoCombustivel
  precoLitro?: number
  observacao?: string | null
}

interface Props {
  veiculos: Veiculo[]
  padrao: PadraoJornada
  /** Esconde o campo de data (ex.: abrir a jornada de hoje) */
  dataFixa?: boolean
  rotuloEnviar: string
  enviando?: boolean
  aoEnviar: (dados: JornadaEntrada) => void
  aoCancelar?: () => void
}

/** Combustíveis que o veículo aceita; sem veículo, todos. */
function aceitos(veiculo: Veiculo | undefined): TipoCombustivel[] {
  if (!veiculo) return COMBUSTIVEIS
  return COMBUSTIVEIS.filter((c) => veiculo.consumos[c] != null)
}

export function FormJornada({ veiculos, padrao, dataFixa, rotuloEnviar, enviando, aoEnviar, aoCancelar }: Props) {
  const veiculoInicial = veiculos.find((v) => v.id === padrao.veiculoPadraoId)
  const {
    register,
    control,
    handleSubmit,
    watch,
    setValue,
    formState: { errors },
  } = useForm<ValoresForm>({
    resolver: zodResolver(esquema),
    defaultValues: {
      data: padrao.data,
      veiculoPadraoId: padrao.veiculoPadraoId ?? '',
      combustivel: padrao.combustivel ?? aceitos(veiculoInicial)[0],
      precoLitro: paraCampo(padrao.precoLitro),
      observacao: padrao.observacao ?? '',
    },
  })

  const veiculoId = watch('veiculoPadraoId')
  const combustivel = watch('combustivel')
  const opcoesCombustivel = aceitos(veiculos.find((v) => v.id === veiculoId))

  // Ao trocar de veículo, não deixa escolhido um combustível que ele não aceita (RN06)
  useEffect(() => {
    if (!opcoesCombustivel.includes(combustivel)) setValue('combustivel', opcoesCombustivel[0])
  }, [opcoesCombustivel, combustivel, setValue])

  function enviar(valores: ValoresForm) {
    aoEnviar({
      data: valores.data,
      veiculoPadraoId: valores.veiculoPadraoId || null,
      combustivel: valores.combustivel,
      precoLitro: lerDecimal(valores.precoLitro),
      observacao: textoOuNulo(valores.observacao),
    })
  }

  return (
    <form onSubmit={handleSubmit(enviar)} className="grid gap-5" noValidate>
      {!dataFixa && <Campo rotulo="Data" type="date" erro={errors.data?.message} {...register('data')} />}

      <Selecao rotulo="Veículo do dia" {...register('veiculoPadraoId')}>
        <option value="">Escolher a cada corrida</option>
        {veiculos.map((veiculo) => (
          <option key={veiculo.id} value={veiculo.id}>
            {veiculo.apelido}
          </option>
        ))}
      </Selecao>

      <Controller
        control={control}
        name="combustivel"
        render={({ field, fieldState }) => (
          <Opcoes
            rotulo="Combustível"
            opcoes={opcoesCombustivel.map((c) => ({ valor: c, nome: NOMES_COMBUSTIVEL[c] }))}
            valor={field.value}
            aoMudar={field.onChange}
            erro={fieldState.error?.message}
          />
        )}
      />

      <Campo
        rotulo="Preço do litro"
        prefixo="R$"
        inputMode="decimal"
        placeholder="6,29"
        dica="O valor que aparece na bomba."
        erro={errors.precoLitro?.message}
        {...register('precoLitro')}
      />

      <Campo
        rotulo="Observação"
        placeholder="Opcional"
        erro={errors.observacao?.message}
        {...register('observacao')}
      />

      <div className="flex flex-col-reverse gap-3 sm:flex-row sm:justify-end">
        {aoCancelar && (
          <Botao variante="secundario" onClick={aoCancelar}>
            Cancelar
          </Botao>
        )}
        <Botao type="submit" carregando={enviando}>
          {rotuloEnviar}
        </Botao>
      </div>
    </form>
  )
}
