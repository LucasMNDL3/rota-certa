import { zodResolver } from '@hookform/resolvers/zod'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { ChevronLeft } from 'lucide-react'
import { useCallback, useEffect, useState } from 'react'
import { Controller, useForm } from 'react-hook-form'
import { Link, useNavigate, useParams } from 'react-router'
import { z } from 'zod'
import { ErroApi, mensagemDeErro } from '../../api/cliente'
import { api, chaves } from '../../api/endpoints'
import { BombaDisplay } from '../../components/BombaDisplay'
import { Aviso, Botao, Campo, Carregando, Opcoes, Selecao, Vazio } from '../../components/ui'
import { hojeIso } from '../../lib/datas'
import {
  NOMES_COMBUSTIVEL,
  formatarCustoPorKm,
  formatarDecimal,
  formatarDuracao,
  formatarKm,
  formatarLitros,
  formatarMoeda,
  formatarPrecoLitro,
  lerDecimal,
  paraCampo,
} from '../../lib/formatar'
import { decimal, decimalOuNulo, textoOuNulo } from '../../lib/validacao'
import { guardarUltimoPreco, lerUltimoPreco } from '../../lib/precosLitro'
import type { Corrida, CorridaEntrada, TipoCombustivel, TipoVeiculo, Veiculo } from '../../types/api'
import { CampoEndereco } from './CampoEndereco'

const PLATAFORMAS = ['iFood', '99Food', 'Rappi', 'Lalamove', 'Loggi', 'Particular']
const COMBUSTIVEIS: TipoCombustivel[] = ['GASOLINA', 'ETANOL', 'DIESEL', 'GNV']
const tipoCombustivel = z.enum(['GASOLINA', 'ETANOL', 'DIESEL', 'GNV'])

/** Combustíveis com consumo cadastrado no veículo, na ordem padrão. */
const combustiveisDo = (veiculo: Veiculo | undefined) =>
  veiculo ? COMBUSTIVEIS.filter((c) => veiculo.consumos[c] != null) : []

const esquema = z
  .object({
    veiculoId: z.string().min(1, 'Escolha o veículo.'),
    combustivel: tipoCombustivel,
    /** Combustível da jornada; não aparece na tela, serve para validar o preço (RN18) */
    combustivelJornada: tipoCombustivel,
    precoLitro: z.string(),
    modo: z.enum(['endereco', 'manual']),
    origem: z.string().max(300),
    destino: z.string().max(300),
    distanciaKm: z.string(),
    valorRecebido: decimal({ obrigatorio: false, maximo: 100_000, permiteZero: true }),
    plataforma: z.string().max(40),
    observacao: z.string().max(500),
  })
  .superRefine((valores, contexto) => {
    if (valores.combustivel !== valores.combustivelJornada) {
      const preco = lerDecimal(valores.precoLitro)
      if (Number.isNaN(preco) || preco <= 0 || preco > 50) {
        contexto.addIssue({ code: 'custom', path: ['precoLitro'], message: 'Informe o preço do litro, como 4,49.' })
      }
    }
    if (valores.modo === 'endereco') {
      if (!valores.origem.trim()) contexto.addIssue({ code: 'custom', path: ['origem'], message: 'Informe de onde saiu.' })
      if (!valores.destino.trim()) contexto.addIssue({ code: 'custom', path: ['destino'], message: 'Informe para onde foi.' })
      return
    }
    const km = lerDecimal(valores.distanciaKm)
    if (Number.isNaN(km) || km <= 0 || km > 2000) {
      contexto.addIssue({ code: 'custom', path: ['distanciaKm'], message: 'Informe os km rodados, entre 0,1 e 2.000.' })
    }
  })

type ValoresForm = z.infer<typeof esquema>

function paraEntrada(valores: ValoresForm): CorridaEntrada {
  const manual = valores.modo === 'manual'
  const outroCombustivel = valores.combustivel !== valores.combustivelJornada
  return {
    veiculoId: valores.veiculoId,
    combustivel: valores.combustivel,
    precoLitro: outroCombustivel ? lerDecimal(valores.precoLitro) : null,
    origem: textoOuNulo(valores.origem),
    destino: textoOuNulo(valores.destino),
    distanciaKm: manual ? lerDecimal(valores.distanciaKm) : null,
    valorRecebido: decimalOuNulo(valores.valorRecebido),
    plataforma: textoOuNulo(valores.plataforma),
    observacao: textoOuNulo(valores.observacao),
  }
}

/** Registro de corrida em dois passos: calcular (simulação) e, conferido o visor, salvar. */
export function NovaCorridaPage() {
  const { jornadaId = '' } = useParams()
  const navigate = useNavigate()
  const queryClient = useQueryClient()
  const [previa, setPrevia] = useState<Corrida | null>(null)

  const jornada = useQuery({ queryKey: chaves.jornada(jornadaId), queryFn: () => api.jornadas.buscar(jornadaId) })
  const veiculos = useQuery({ queryKey: chaves.veiculos(), queryFn: () => api.veiculos.listar() })
  const provedor = useQuery({ queryKey: chaves.provedor, queryFn: api.mapa.provedor, staleTime: Infinity })

  const {
    register,
    control,
    handleSubmit,
    watch,
    setValue,
    reset,
    getValues,
    formState: { errors },
  } = useForm<ValoresForm>({
    resolver: zodResolver(esquema),
    defaultValues: {
      veiculoId: '',
      combustivel: 'GASOLINA',
      combustivelJornada: 'GASOLINA',
      precoLitro: '',
      modo: 'endereco',
      origem: '',
      destino: '',
      distanciaKm: '',
      valorRecebido: '',
      plataforma: '',
      observacao: '',
    },
  })

  const corridasDaJornada = useQuery({
    queryKey: chaves.corridas(jornadaId),
    queryFn: () => api.corridas.listar(jornadaId),
  })

  // Preço sugerido para um combustível: o da última corrida da jornada com ele, ou o último usado neste navegador
  const sugerirPreco = useCallback(
    (combustivel: TipoCombustivel): string => {
      const daJornada = [...(corridasDaJornada.data ?? [])].reverse().find((c) => c.combustivel === combustivel)
      return paraCampo(daJornada?.precoLitro ?? lerUltimoPreco(combustivel))
    },
    [corridasDaJornada.data],
  )

  // Preenche veículo e combustível padrão da jornada assim que os dados chegam
  useEffect(() => {
    if (jornada.data && veiculos.data && !getValues('veiculoId')) {
      const padraoAtivo = veiculos.data.some((v) => v.id === jornada.data.veiculoPadraoId)
      const padrao = padraoAtivo ? jornada.data.veiculoPadraoId! : (veiculos.data[0]?.id ?? '')
      const aceitos = combustiveisDo(veiculos.data.find((v) => v.id === padrao))
      const combustivel = aceitos.includes(jornada.data.combustivel) ? jornada.data.combustivel : (aceitos[0] ?? jornada.data.combustivel)
      reset({
        ...getValues(),
        veiculoId: padrao,
        combustivel,
        combustivelJornada: jornada.data.combustivel,
        precoLitro: combustivel === jornada.data.combustivel ? '' : sugerirPreco(combustivel),
      })
    }
  }, [jornada.data, veiculos.data, getValues, reset, sugerirPreco])

  const escolherCombustivel = useCallback(
    (combustivel: TipoCombustivel) => {
      setValue('combustivel', combustivel)
      setValue('precoLitro', combustivel === getValues('combustivelJornada') ? '' : sugerirPreco(combustivel))
    },
    [setValue, getValues, sugerirPreco],
  )

  // Ao trocar de veículo, troca também o combustível se o novo veículo não aceitar o atual
  const veiculoId = watch('veiculoId')
  const combustivelEscolhido = watch('combustivel')
  const aceitosPeloVeiculo = combustiveisDo(veiculos.data?.find((v) => v.id === veiculoId))
  useEffect(() => {
    if (aceitosPeloVeiculo.length > 0 && !aceitosPeloVeiculo.includes(combustivelEscolhido)) {
      const jornadaUsa = getValues('combustivelJornada')
      escolherCombustivel(aceitosPeloVeiculo.includes(jornadaUsa) ? jornadaUsa : aceitosPeloVeiculo[0])
    }
  }, [aceitosPeloVeiculo, combustivelEscolhido, getValues, escolherCombustivel])

  const simular = useMutation({
    mutationFn: (valores: ValoresForm) => api.corridas.simular(jornadaId, paraEntrada(valores)),
    onSuccess: setPrevia,
  })

  // Qualquer mudança no formulário invalida a prévia e o erro do último cálculo:
  // o que aparece na tela precisa refletir o que será salvo
  const { reset: limparCalculo } = simular
  useEffect(() => {
    const assinatura = watch(() => {
      setPrevia(null)
      limparCalculo()
    })
    return () => assinatura.unsubscribe()
  }, [watch, limparCalculo])

  const salvar = useMutation({
    mutationFn: () => api.corridas.registrar(jornadaId, paraEntrada(getValues())),
    onSuccess: async (corrida) => {
      guardarUltimoPreco(corrida.combustivel, corrida.precoLitro)
      await Promise.all([
        queryClient.invalidateQueries({ queryKey: chaves.corridas(jornadaId) }),
        queryClient.invalidateQueries({ queryKey: chaves.resumoJornada(jornadaId) }),
        queryClient.invalidateQueries({ queryKey: chaves.todosPeriodos }),
      ])
      navigate(jornada.data?.data === hojeIso() ? '/' : `/jornadas/${jornadaId}`)
    },
  })

  if (jornada.isPending || veiculos.isPending) return <Carregando />
  if (jornada.isError) return <Aviso>{mensagemDeErro(jornada.error)}</Aviso>
  if (veiculos.isError) return <Aviso>{mensagemDeErro(veiculos.error)}</Aviso>
  if (veiculos.data.length === 0) {
    return (
      <Vazio
        titulo="Nenhum veículo ativo"
        texto="Cadastre ou reative um veículo para registrar corridas."
        acao={<Link to="/veiculos?novo=1" className="font-semibold text-placa underline underline-offset-2">Cadastrar veículo</Link>}
      />
    )
  }

  const modo = watch('modo')
  const voltarPara = jornada.data.data === hojeIso() ? '/' : `/jornadas/${jornadaId}`
  const erroSimulacao = simular.error
  const falhaNoMapa =
    modo === 'endereco' && erroSimulacao instanceof ErroApi && [422, 503].includes(erroSimulacao.status)

  return (
    <div>
      <Link to={voltarPara} className="inline-flex min-h-11 items-center gap-1 font-semibold text-asfalto-suave hover:text-asfalto">
        <ChevronLeft className="size-5" aria-hidden="true" />
        Voltar
      </Link>
      <h1 className="mt-2 text-3xl font-extrabold tracking-tight">Nova corrida</h1>
      <p className="mt-1 text-asfalto-suave">
        Jornada com {NOMES_COMBUSTIVEL[jornada.data.combustivel].toLowerCase()} a {formatarPrecoLitro(jornada.data.precoLitro)} o litro.
      </p>

      <form
        className="mt-6 grid gap-5"
        noValidate
        onSubmit={previa ? (evento) => { evento.preventDefault(); salvar.mutate() } : handleSubmit((v) => simular.mutate(v))}
      >
        <Selecao rotulo="Veículo" erro={errors.veiculoId?.message} {...register('veiculoId')}>
          {veiculos.data.map((veiculo) => (
            <option key={veiculo.id} value={veiculo.id}>
              {veiculo.apelido}
            </option>
          ))}
        </Selecao>

        {(aceitosPeloVeiculo.length > 1 || combustivelEscolhido !== jornada.data.combustivel) && (
          <Opcoes
            rotulo="Combustível desta corrida"
            opcoes={aceitosPeloVeiculo.map((c) => ({ valor: c, nome: NOMES_COMBUSTIVEL[c] }))}
            valor={combustivelEscolhido}
            aoMudar={escolherCombustivel}
          />
        )}

        {combustivelEscolhido !== jornada.data.combustivel && (
          <Campo
            rotulo={`Preço do litro de ${NOMES_COMBUSTIVEL[combustivelEscolhido].toLowerCase()}`}
            prefixo="R$"
            inputMode="decimal"
            placeholder="4,49"
            dica={`A jornada está com ${NOMES_COMBUSTIVEL[jornada.data.combustivel].toLowerCase()}. Informe quanto pagou neste combustível.`}
            erro={errors.precoLitro?.message}
            {...register('precoLitro')}
          />
        )}

        <Controller
          control={control}
          name="modo"
          render={({ field }) => (
            <Opcoes
              rotulo="Como saber a distância"
              opcoes={[
                { valor: 'endereco', nome: 'Pelos endereços' },
                { valor: 'manual', nome: 'Digitar os km' },
              ]}
              valor={field.value}
              aoMudar={field.onChange}
            />
          )}
        />

        {modo === 'endereco' ? (
          <div className="grid gap-4">
            {provedor.data?.simulado && (
              <Aviso tom="atencao">
                Mapa em modo simulado: os km são aproximados. Para distâncias reais, o servidor precisa da chave do
                OpenRouteService (ORS_API_KEY).
              </Aviso>
            )}
            <Controller
              control={control}
              name="origem"
              render={({ field }) => (
                <CampoEndereco
                  rotulo="Saída"
                  placeholder="Restaurante, loja ou endereço"
                  valor={field.value}
                  aoMudar={field.onChange}
                  erro={errors.origem?.message}
                />
              )}
            />
            <Controller
              control={control}
              name="destino"
              render={({ field }) => (
                <CampoEndereco
                  rotulo="Entrega"
                  placeholder="Endereço do cliente"
                  valor={field.value}
                  aoMudar={field.onChange}
                  erro={errors.destino?.message}
                />
              )}
            />
          </div>
        ) : (
          <Campo
            rotulo="Distância percorrida"
            inputMode="decimal"
            sufixo="km"
            placeholder="7,4"
            erro={errors.distanciaKm?.message}
            {...register('distanciaKm')}
          />
        )}

        <Campo
          rotulo="Quanto você recebeu"
          prefixo="R$"
          inputMode="decimal"
          placeholder="Opcional"
          dica="Sem o valor, a corrida entra só como custo."
          erro={errors.valorRecebido?.message}
          {...register('valorRecebido')}
        />

        <Controller
          control={control}
          name="plataforma"
          render={({ field }) => (
            <Opcoes
              rotulo="Plataforma"
              opcional
              opcoes={PLATAFORMAS.map((p) => ({ valor: p, nome: p }))}
              valor={field.value}
              aoMudar={field.onChange}
            />
          )}
        />

        {erroSimulacao && (
          <Aviso>
            <p>{mensagemDeErro(erroSimulacao)}</p>
            {falhaNoMapa && (
              <button
                type="button"
                className="mt-2 font-semibold underline underline-offset-2"
                onClick={() => setValue('modo', 'manual')}
              >
                Digitar os km desta corrida
              </button>
            )}
          </Aviso>
        )}

        {previa && <Previa corrida={previa} tipoVeiculo={veiculos.data.find((v) => v.id === previa.veiculoId)?.tipo} />}
        {salvar.isError && <Aviso>{mensagemDeErro(salvar.error)}</Aviso>}

        <Botao type="submit" largo carregando={simular.isPending || salvar.isPending} className="min-h-14 text-lg">
          {previa ? 'Salvar corrida' : 'Calcular custo'}
        </Botao>
      </form>
    </div>
  )
}

const NOME_MEDIA: Record<TipoVeiculo, string> = { MOTO: 'média de moto', CARRO: 'média de carro' }
const ROTULO_PRECO: Record<TipoCombustivel, string> = {
  GASOLINA: 'Preço da gasolina',
  ETANOL: 'Preço do etanol',
  DIESEL: 'Preço do diesel',
  GNV: 'Preço do GNV',
}

function Previa({ corrida, tipoVeiculo }: { corrida: Corrida; tipoVeiculo?: TipoVeiculo }) {
  return (
    <div className="grid gap-3" aria-live="polite">
      <BombaDisplay
        legenda="Prévia: confira antes de salvar"
        destaque={{
          rotulo: 'Total a pagar',
          unidade: 'R$',
          valor: corrida.custoCombustivel,
          casas: 2,
          inteiros: 3,
          acessivel: `Custo de combustível: ${formatarMoeda(corrida.custoCombustivel)}`,
        }}
        leituras={[
          { rotulo: 'Distância', unidade: 'km', valor: corrida.distanciaKm, casas: 2, inteiros: 3, acessivel: formatarKm(corrida.distanciaKm) },
          { rotulo: 'Litros', unidade: 'L', valor: corrida.litros, casas: 3, inteiros: 2, acessivel: formatarLitros(corrida.litros) },
          { rotulo: ROTULO_PRECO[corrida.combustivel], unidade: 'R$', valor: corrida.precoLitro, casas: 3, inteiros: 2, acessivel: formatarPrecoLitro(corrida.precoLitro) },
        ]}
      />
      <dl className="grid gap-2 rounded-lg border border-linha bg-white p-4">
        <div className="flex items-baseline justify-between gap-3">
          <dt className="text-asfalto-suave">Combustível</dt>
          <dd className="font-semibold">{formatarMoeda(corrida.custoCombustivel)}</dd>
        </div>
        <div className="flex items-baseline justify-between gap-3">
          <dt className="text-asfalto-suave">
            Desgaste do veículo
            <span className="block text-xs">
              {tipoVeiculo ? `${NOME_MEDIA[tipoVeiculo]}: ` : ''}
              {formatarCustoPorKm(corrida.custoDesgasteKm)} × {formatarDecimal(corrida.distanciaKm)} km
            </span>
          </dt>
          <dd className="font-semibold">{formatarMoeda(corrida.custoDesgaste)}</dd>
        </div>
        <div className="mt-1 flex items-baseline justify-between gap-3 border-t-2 border-dashed border-linha pt-2">
          <dt className="font-bold">Custo da corrida</dt>
          <dd className="text-xl font-bold">{formatarMoeda(corrida.custoTotal)}</dd>
        </div>
      </dl>
      {corrida.origem?.endereco && corrida.destino?.endereco && (
        <dl className="grid gap-2 rounded-lg border border-linha bg-white p-4 text-sm">
          <div>
            <dt className="font-semibold">Saída entendida pelo mapa</dt>
            <dd className="text-asfalto-suave">{corrida.origem.endereco}</dd>
          </div>
          <div>
            <dt className="font-semibold">Entrega entendida pelo mapa</dt>
            <dd className="text-asfalto-suave">{corrida.destino.endereco}</dd>
          </div>
          {corrida.duracaoMinutos != null && (
            <div>
              <dt className="font-semibold">Tempo estimado sem trânsito</dt>
              <dd className="text-asfalto-suave">{formatarDuracao(corrida.duracaoMinutos)}</dd>
            </div>
          )}
        </dl>
      )}
      {corrida.valorRecebido != null && (
        <p className="text-center font-semibold">
          Sobra desta corrida, descontado o custo: {formatarMoeda(corrida.saldo)}
        </p>
      )}
    </div>
  )
}
