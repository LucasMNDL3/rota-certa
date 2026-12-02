import { zodResolver } from '@hookform/resolvers/zod'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { ChevronLeft } from 'lucide-react'
import { useEffect, useState } from 'react'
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
  formatarDuracao,
  formatarKm,
  formatarLitros,
  formatarMoeda,
  formatarPrecoLitro,
  lerDecimal,
} from '../../lib/formatar'
import { decimal, decimalOuNulo, textoOuNulo } from '../../lib/validacao'
import type { Corrida, CorridaEntrada } from '../../types/api'
import { CampoEndereco } from './CampoEndereco'

const PLATAFORMAS = ['iFood', '99Food', 'Rappi', 'Lalamove', 'Loggi', 'Particular']

const esquema = z
  .object({
    veiculoId: z.string().min(1, 'Escolha o veículo.'),
    modo: z.enum(['endereco', 'manual']),
    origem: z.string().max(300),
    destino: z.string().max(300),
    distanciaKm: z.string(),
    valorRecebido: decimal({ obrigatorio: false, maximo: 100_000, permiteZero: true }),
    plataforma: z.string().max(40),
    observacao: z.string().max(500),
  })
  .superRefine((valores, contexto) => {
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
  return {
    veiculoId: valores.veiculoId,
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
      modo: 'endereco',
      origem: '',
      destino: '',
      distanciaKm: '',
      valorRecebido: '',
      plataforma: '',
      observacao: '',
    },
  })

  // Preenche o veículo padrão da jornada assim que os dados chegam
  useEffect(() => {
    if (jornada.data && veiculos.data && !getValues('veiculoId')) {
      const padraoAtivo = veiculos.data.some((v) => v.id === jornada.data.veiculoPadraoId)
      const padrao = padraoAtivo ? jornada.data.veiculoPadraoId! : (veiculos.data[0]?.id ?? '')
      reset({ ...getValues(), veiculoId: padrao })
    }
  }, [jornada.data, veiculos.data, getValues, reset])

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
    onSuccess: async () => {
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
        {NOMES_COMBUSTIVEL[jornada.data.combustivel]} a {formatarPrecoLitro(jornada.data.precoLitro)} o litro, como
        definido na jornada.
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

        {previa && <Previa corrida={previa} />}
        {salvar.isError && <Aviso>{mensagemDeErro(salvar.error)}</Aviso>}

        <Botao type="submit" largo carregando={simular.isPending || salvar.isPending} className="min-h-14 text-lg">
          {previa ? 'Salvar corrida' : 'Calcular custo'}
        </Botao>
      </form>
    </div>
  )
}

function Previa({ corrida }: { corrida: Corrida }) {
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
          { rotulo: 'Preço do litro', unidade: 'R$', valor: corrida.precoLitro, casas: 3, inteiros: 2, acessivel: formatarPrecoLitro(corrida.precoLitro) },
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
            {corrida.custoDesgasteKm > 0 && <span className="block text-xs">{formatarCustoPorKm(corrida.custoDesgasteKm)}</span>}
          </dt>
          <dd className="font-semibold">{formatarMoeda(corrida.custoDesgaste)}</dd>
        </div>
        <div className="mt-1 flex items-baseline justify-between gap-3 border-t-2 border-dashed border-linha pt-2">
          <dt className="font-bold">Custo da corrida</dt>
          <dd className="text-xl font-bold">{formatarMoeda(corrida.custoTotal)}</dd>
        </div>
        {corrida.custoDesgasteKm === 0 && (
          <p className="text-sm text-asfalto-suave">
            Pneus, óleo e revisão ainda não entram nesta conta.{' '}
            <Link to="/veiculos" className="font-semibold text-placa underline underline-offset-2">
              Cadastre o desgaste do veículo
            </Link>
            .
          </p>
        )}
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
