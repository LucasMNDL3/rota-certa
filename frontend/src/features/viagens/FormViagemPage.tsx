import { zodResolver } from '@hookform/resolvers/zod'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { ChevronLeft } from 'lucide-react'
import { useCallback, useEffect, useMemo, useState } from 'react'
import { Controller, useForm } from 'react-hook-form'
import { Link, useNavigate, useParams, useSearchParams } from 'react-router'
import { z } from 'zod'
import { mensagemDeErro } from '../../api/cliente'
import { api, chaves } from '../../api/endpoints'
import { AvisoDeErro } from '../../components/AvisoDeChoques'
import { Aviso, Botao, Campo, Carregando, Opcoes, Superficie, Vazio } from '../../components/ui'
import { cnhCobre, cnhVencidaEm } from '../../lib/cnh'
import { dataEHora, hojeIso, paraInstante, somarDias } from '../../lib/datas'
import {
  NOMES_COMBUSTIVEL,
  NOMES_TIPO_VEICULO,
  formatarDiaMes,
  formatarDuracao,
  lerDecimal,
  paraCampo,
} from '../../lib/formatar'
import { guardarOrigemPadrao, lerOrigemPadrao } from '../../lib/preferencias'
import { guardarUltimoPreco, lerUltimoPreco } from '../../lib/precosLitro'
import { decimal, textoOuNulo } from '../../lib/validacao'
import type { Motorista, Ocupacao, Passageiro, TipoCombustivel, Veiculo, Viagem, ViagemEntrada } from '../../types/api'
import { CampoEndereco } from './CampoEndereco'
import { EscolhaDePassageiros } from './EscolhaDePassageiros'
import { EscolhaDeRecurso, type OpcaoRecurso } from './EscolhaDeRecurso'
import { ListaDeDestinos } from './ListaDeDestinos'
import { ReciboViagem } from './ReciboViagem'

const COMBUSTIVEIS: TipoCombustivel[] = ['GASOLINA', 'ETANOL', 'DIESEL', 'GNV']
const DATA = /^\d{4}-\d{2}-\d{2}$/
const HORA = /^\d{2}:\d{2}$/

const esquema = z
  .object({
    dataSaida: z.string().regex(DATA, 'Informe a data.'),
    horaSaida: z.string().regex(HORA, 'Informe a hora.'),
    dataRetorno: z.string().regex(DATA, 'Informe a data.'),
    horaRetorno: z.string().regex(HORA, 'Informe a hora.'),
    veiculoId: z.string().min(1, 'Escolha o veículo.'),
    motoristaId: z.string().min(1, 'Escolha o motorista.'),
    passageiroIds: z.array(z.string()),
    origem: z.string().trim().min(1, 'Informe de onde a viagem sai.').max(300),
    destinos: z.array(z.string().max(300)),
    retornaAOrigem: z.boolean(),
    modo: z.enum(['mapa', 'manual']),
    distanciaKm: z.string(),
    combustivel: z.enum(['GASOLINA', 'ETANOL', 'DIESEL', 'GNV']),
    precoLitro: decimal({ maximo: 50 }),
    observacao: z.string().max(500),
  })
  .superRefine((v, contexto) => {
    if (DATA.test(v.dataSaida) && HORA.test(v.horaSaida) && DATA.test(v.dataRetorno) && HORA.test(v.horaRetorno)) {
      if (paraInstante(v.dataRetorno, v.horaRetorno) <= paraInstante(v.dataSaida, v.horaSaida)) {
        contexto.addIssue({ code: 'custom', path: ['horaRetorno'], message: 'O retorno deve ser depois da saída.' })
      }
    }
    if (v.destinos.length === 0) {
      contexto.addIssue({ code: 'custom', path: ['destinos', 0], message: 'Informe pelo menos um destino.' })
    }
    v.destinos.forEach((destino, indice) => {
      if (!destino.trim()) {
        contexto.addIssue({ code: 'custom', path: ['destinos', indice], message: 'Preencha ou remova este destino.' })
      }
    })
    if (v.modo === 'manual') {
      const km = lerDecimal(v.distanciaKm)
      if (Number.isNaN(km) || km <= 0 || km > 20_000) {
        contexto.addIssue({ code: 'custom', path: ['distanciaKm'], message: 'Informe os km, entre 0,1 e 20.000.' })
      }
    }
  })

type ValoresForm = z.infer<typeof esquema>

function paraEntrada(valores: ValoresForm): ViagemEntrada {
  return {
    veiculoId: valores.veiculoId,
    motoristaId: valores.motoristaId,
    passageiroIds: valores.passageiroIds,
    saida: paraInstante(valores.dataSaida, valores.horaSaida),
    retorno: paraInstante(valores.dataRetorno, valores.horaRetorno),
    origem: valores.origem.trim(),
    destinos: valores.destinos.map((destino) => destino.trim()).filter(Boolean),
    retornaAOrigem: valores.retornaAOrigem,
    distanciaKm: valores.modo === 'manual' ? lerDecimal(valores.distanciaKm) : null,
    combustivel: valores.combustivel,
    precoLitro: lerDecimal(valores.precoLitro),
    observacao: textoOuNulo(valores.observacao),
  }
}

const combustiveisDo = (veiculo: Veiculo | undefined) =>
  veiculo ? COMBUSTIVEIS.filter((combustivel) => veiculo.consumos[combustivel] != null) : []

/** Período válido digitado no formulário, em instantes UTC; nulo enquanto incompleto. */
function periodoDigitado(v: Pick<ValoresForm, 'dataSaida' | 'horaSaida' | 'dataRetorno' | 'horaRetorno'>) {
  if (!DATA.test(v.dataSaida) || !HORA.test(v.horaSaida) || !DATA.test(v.dataRetorno) || !HORA.test(v.horaRetorno)) {
    return null
  }
  const saida = paraInstante(v.dataSaida, v.horaSaida)
  const retorno = paraInstante(v.dataRetorno, v.horaRetorno)
  return retorno > saida ? { saida, retorno } : null
}

export function FormViagemPage() {
  const { viagemId } = useParams()
  const viagem = useQuery({
    queryKey: chaves.viagem(viagemId ?? ''),
    queryFn: () => api.viagens.buscar(viagemId!),
    enabled: Boolean(viagemId),
  })
  const veiculos = useQuery({ queryKey: chaves.veiculos(), queryFn: () => api.veiculos.listar() })
  const motoristas = useQuery({ queryKey: chaves.motoristas(), queryFn: () => api.motoristas.listar() })
  const passageiros = useQuery({ queryKey: chaves.passageiros(), queryFn: () => api.passageiros.listar() })
  const provedor = useQuery({ queryKey: chaves.provedor, queryFn: api.mapa.provedor, staleTime: Infinity })

  const consultas = [veiculos, motoristas, passageiros, ...(viagemId ? [viagem] : [])]
  const falha = consultas.find((consulta) => consulta.isError)
  if (falha) return <Aviso>{mensagemDeErro(falha.error)}</Aviso>
  if (consultas.some((consulta) => consulta.isPending)) return <Carregando />

  if (viagem.data?.situacao === 'CANCELADA') {
    return <Aviso tom="atencao">Esta viagem foi cancelada e não pode mais ser alterada.</Aviso>
  }

  return (
    <FormularioViagem
      key={viagem.data?.id ?? 'nova'}
      viagem={viagem.data}
      veiculos={veiculos.data!}
      motoristas={motoristas.data!}
      passageiros={passageiros.data!}
      mapaSimulado={provedor.data?.simulado ?? false}
    />
  )
}

interface PropsFormulario {
  viagem?: Viagem
  veiculos: Veiculo[]
  motoristas: Motorista[]
  passageiros: Passageiro[]
  mapaSimulado: boolean
}

function valoresIniciais(viagem: Viagem | undefined, parametros: URLSearchParams, veiculos: Veiculo[]): ValoresForm {
  if (viagem) {
    const saida = dataEHora(viagem.saida)
    const retorno = dataEHora(viagem.retorno)
    return {
      dataSaida: saida.data,
      horaSaida: saida.hora,
      dataRetorno: retorno.data,
      horaRetorno: retorno.hora,
      veiculoId: viagem.veiculo.id,
      motoristaId: viagem.motorista.id,
      passageiroIds: viagem.passageiros.map((passageiro) => passageiro.id),
      origem: viagem.origem.endereco,
      destinos: viagem.destinos.map((destino) => destino.endereco),
      retornaAOrigem: viagem.retornaAOrigem,
      modo: viagem.modoDistancia === 'MANUAL' ? 'manual' : 'mapa',
      distanciaKm: viagem.modoDistancia === 'MANUAL' ? paraCampo(viagem.distanciaKm) : '',
      combustivel: viagem.combustivel,
      precoLitro: paraCampo(viagem.precoLitro),
      observacao: viagem.observacao ?? '',
    }
  }
  const data = parametros.get('data') ?? somarDias(hojeIso(), 1)
  // Vindo da agenda do dia, a hora clicada vira a saída, com 4 horas de viagem sugeridas
  const hora = HORA.test(parametros.get('hora') ?? '') ? parametros.get('hora')! : '07:00'
  const horaDeVolta = Number(hora.slice(0, 2)) + (parametros.has('hora') ? 4 : 11)
  const retorno = horaDeVolta <= 23 ? `${String(horaDeVolta).padStart(2, '0')}:00` : '23:59'
  const veiculoId = veiculos.some((v) => v.id === parametros.get('veiculoId')) ? parametros.get('veiculoId')! : ''
  const combustivel = combustiveisDo(veiculos.find((v) => v.id === veiculoId))[0] ?? 'GASOLINA'
  return {
    dataSaida: data,
    horaSaida: hora,
    dataRetorno: data,
    horaRetorno: retorno,
    veiculoId,
    motoristaId: parametros.get('motoristaId') ?? '',
    passageiroIds: [],
    origem: lerOrigemPadrao(),
    destinos: [''],
    retornaAOrigem: true,
    modo: 'mapa',
    distanciaKm: '',
    combustivel,
    precoLitro: paraCampo(lerUltimoPreco(combustivel)),
    observacao: '',
  }
}

/** Agrupa as ocupações por recurso e id: "VEICULO:uuid" → motivo. */
function indexarOcupacoes(ocupacoes: Ocupacao[] | undefined): Map<string, string> {
  const indice = new Map<string, string>()
  for (const ocupacao of ocupacoes ?? []) {
    const chave = `${ocupacao.recurso}:${ocupacao.recursoId}`
    if (!indice.has(chave)) indice.set(chave, ocupacao.motivo)
  }
  return indice
}

function FormularioViagem({ viagem, veiculos, motoristas, passageiros, mapaSimulado }: PropsFormulario) {
  const [parametros] = useSearchParams()
  const navigate = useNavigate()
  const queryClient = useQueryClient()
  const [previa, setPrevia] = useState<Viagem | null>(null)
  const [iniciais] = useState(() => valoresIniciais(viagem, parametros, veiculos))

  const {
    register,
    control,
    handleSubmit,
    watch,
    setValue,
    getValues,
    formState: { errors },
  } = useForm<ValoresForm>({ resolver: zodResolver(esquema), defaultValues: iniciais })

  const valores = watch()
  const periodo = periodoDigitado(valores)

  const disponibilidade = useQuery({
    queryKey: chaves.disponibilidade(periodo?.saida ?? '', periodo?.retorno ?? '', viagem?.id),
    queryFn: () => api.viagens.disponibilidade(periodo!.saida, periodo!.retorno, viagem?.id),
    enabled: periodo !== null,
    placeholderData: (anteriores) => anteriores,
  })
  const ocupacoes = useMemo(() => indexarOcupacoes(disponibilidade.data), [disponibilidade.data])

  const veiculoEscolhido = veiculos.find((veiculo) => veiculo.id === valores.veiculoId)
  const aceitos = combustiveisDo(veiculoEscolhido)

  const escolherCombustivel = useCallback(
    (combustivel: TipoCombustivel) => {
      setValue('combustivel', combustivel)
      const lembrado = lerUltimoPreco(combustivel)
      if (lembrado !== null) setValue('precoLitro', paraCampo(lembrado))
    },
    [setValue],
  )

  // Trocou para um veículo que não aceita o combustível escolhido: muda para um que ele aceita
  const combustivelAtual = valores.combustivel
  useEffect(() => {
    if (aceitos.length > 0 && !aceitos.includes(combustivelAtual)) escolherCombustivel(aceitos[0])
  }, [aceitos, combustivelAtual, escolherCombustivel])

  const simular = useMutation({
    mutationFn: (dados: ViagemEntrada) => api.viagens.simular(dados),
    onSuccess: setPrevia,
  })

  const salvar = useMutation({
    mutationFn: (dados: ViagemEntrada) => (viagem ? api.viagens.alterar(viagem.id, dados) : api.viagens.agendar(dados)),
    onSuccess: async (salva) => {
      guardarUltimoPreco(salva.combustivel, salva.precoLitro)
      guardarOrigemPadrao(getValues('origem').trim())
      await Promise.all([
        queryClient.invalidateQueries({ queryKey: chaves.todasViagens }),
        queryClient.invalidateQueries({ queryKey: chaves.viagem(salva.id) }),
        queryClient.invalidateQueries({ queryKey: ['disponibilidade'] }),
        queryClient.invalidateQueries({ queryKey: chaves.todosPeriodos }),
      ])
      navigate(`/viagens/${salva.id}`)
    },
  })

  // Qualquer mudança no formulário invalida a prévia: o que aparece precisa ser o que será salvo
  const { reset: limparSimulacao } = simular
  const { reset: limparGravacao } = salvar
  useEffect(() => {
    const assinatura = watch(() => {
      setPrevia(null)
      limparSimulacao()
      limparGravacao()
    })
    return () => assinatura.unsubscribe()
  }, [watch, limparSimulacao, limparGravacao])

  const diaDoRetorno = periodo ? dataEHora(periodo.retorno).data : null

  const opcoesVeiculos: OpcaoRecurso[] = veiculos.map((veiculo) => ({
    id: veiculo.id,
    titulo: veiculo.prefixo,
    detalhe: `${[NOMES_TIPO_VEICULO[veiculo.tipo], veiculo.modelo].filter(Boolean).join(' ')}, ${veiculo.lugares} ${
      veiculo.lugares === 1 ? 'lugar' : 'lugares'
    }, CNH ${veiculo.categoriaCnh}`,
    bloqueio:
      ocupacoes.get(`VEICULO:${veiculo.id}`) ??
      (valores.passageiroIds.length > veiculo.lugares
        ? `Cabem ${veiculo.lugares} passageiros, a viagem tem ${valores.passageiroIds.length}`
        : undefined),
  }))

  const opcoesMotoristas: OpcaoRecurso[] = motoristas.map((motorista) => ({
    id: motorista.id,
    titulo: motorista.nome,
    detalhe: `CNH ${motorista.categoriaCnh}`,
    bloqueio:
      ocupacoes.get(`MOTORISTA:${motorista.id}`) ??
      (veiculoEscolhido && !cnhCobre(motorista.categoriaCnh, veiculoEscolhido.categoriaCnh)
        ? `O ${veiculoEscolhido.prefixo} exige CNH ${veiculoEscolhido.categoriaCnh}`
        : undefined) ??
      (diaDoRetorno && cnhVencidaEm(motorista.validadeCnh, diaDoRetorno)
        ? `CNH vence em ${formatarDiaMes(motorista.validadeCnh)}, antes do retorno`
        : undefined),
  }))

  const passageirosOcupados = new Map(
    [...ocupacoes].filter(([chave]) => chave.startsWith('PASSAGEIRO:')).map(([chave, motivo]) => [chave.slice(11), motivo]),
  )

  const duracao = periodo
    ? Math.round((new Date(periodo.retorno).getTime() - new Date(periodo.saida).getTime()) / 60_000)
    : null
  const voltar = viagem ? `/viagens/${viagem.id}` : '/'

  return (
    <div>
      <Link to={voltar} className="inline-flex min-h-11 items-center gap-1 font-semibold text-grafite-suave hover:text-grafite">
        <ChevronLeft className="size-5" aria-hidden="true" />
        {viagem ? 'Voltar para a viagem' : 'Agenda'}
      </Link>
      <h1 className="mt-2 text-[1.75rem] font-bold leading-tight tracking-tight sm:text-[2rem]">{viagem ? 'Editar viagem' : 'Nova viagem'}</h1>

      <form
        noValidate
        className="mt-6 grid items-start gap-6 lg:grid-cols-[minmax(0,1fr)_23rem]"
        onSubmit={
          previa
            ? (evento) => {
                evento.preventDefault()
                salvar.mutate(paraEntrada(getValues()))
              }
            : handleSubmit((v) => simular.mutate(paraEntrada(v)))
        }
      >
        <div className="grid gap-6">
          <Superficie className="grid gap-4 p-4 sm:p-5">
            <h2 className="text-lg font-bold">Quando</h2>
            <div className="grid gap-4 sm:grid-cols-2">
              <div className="grid grid-cols-[1fr_8.5rem] gap-2">
                <Campo rotulo="Saída" type="date" erro={errors.dataSaida?.message} {...register('dataSaida')} />
                <Campo rotulo="Hora" type="time" erro={errors.horaSaida?.message} {...register('horaSaida')} />
              </div>
              <div className="grid grid-cols-[1fr_8.5rem] gap-2">
                <Campo rotulo="Retorno" type="date" erro={errors.dataRetorno?.message} {...register('dataRetorno')} />
                <Campo rotulo="Hora" type="time" erro={errors.horaRetorno?.message} {...register('horaRetorno')} />
              </div>
            </div>
            {duracao !== null && (
              <p className="text-sm text-grafite-suave">
                Fora da garagem por {formatarDuracao(duracao)}. Veículo, motorista e passageiros ficam reservados nesse
                horário.
              </p>
            )}
          </Superficie>

          <Superficie className="grid gap-5 p-4 sm:p-5">
            <div>
              <h2 className="text-lg font-bold">Quem vai</h2>
              <p className="text-sm text-grafite-suave">
                {periodo
                  ? disponibilidade.isFetching
                    ? 'Conferindo a agenda…'
                    : 'Quem já tem compromisso nesse horário aparece bloqueado, com o motivo.'
                  : 'Preencha saída e retorno para ver quem está livre.'}
              </p>
            </div>
            <Controller
              control={control}
              name="veiculoId"
              render={({ field }) => (
                <EscolhaDeRecurso
                  rotulo="Veículo"
                  opcoes={opcoesVeiculos}
                  valor={field.value}
                  aoMudar={field.onChange}
                  erro={errors.veiculoId?.message}
                  vazio={
                    <Vazio
                      titulo="Nenhum veículo ativo"
                      texto="Cadastre a frota antes de agendar viagens."
                      acao={<Link to="/veiculos?novo=1" className="font-semibold text-marca-texto underline underline-offset-2">Cadastrar veículo</Link>}
                    />
                  }
                />
              )}
            />
            <Controller
              control={control}
              name="motoristaId"
              render={({ field }) => (
                <EscolhaDeRecurso
                  rotulo="Motorista"
                  opcoes={opcoesMotoristas}
                  valor={field.value}
                  aoMudar={field.onChange}
                  erro={errors.motoristaId?.message}
                  vazio={
                    <Vazio
                      titulo="Nenhum motorista ativo"
                      texto="Cadastre os motoristas com a CNH para escalá-los."
                      acao={<Link to="/motoristas" className="font-semibold text-marca-texto underline underline-offset-2">Cadastrar motorista</Link>}
                    />
                  }
                />
              )}
            />
            <Controller
              control={control}
              name="passageiroIds"
              render={({ field }) => (
                <EscolhaDePassageiros
                  passageiros={passageiros}
                  selecionados={field.value}
                  aoMudar={field.onChange}
                  ocupados={passageirosOcupados}
                  lugares={veiculoEscolhido?.lugares ?? null}
                />
              )}
            />
          </Superficie>

          <Superficie className="grid gap-5 p-4 sm:p-5">
            <h2 className="text-lg font-bold">Percurso</h2>
            <Controller
              control={control}
              name="origem"
              render={({ field }) => (
                <CampoEndereco
                  rotulo="Sai de"
                  valor={field.value}
                  aoMudar={field.onChange}
                  placeholder="Garagem, cidade ou endereço"
                  erro={errors.origem?.message}
                />
              )}
            />
            <Controller
              control={control}
              name="destinos"
              render={({ field }) => (
                <ListaDeDestinos
                  destinos={field.value}
                  aoMudar={field.onChange}
                  erros={field.value.map((_, indice) => errors.destinos?.[indice]?.message)}
                />
              )}
            />
            <label className="flex min-h-11 w-fit cursor-pointer items-center gap-2 font-semibold">
              <input type="checkbox" className="size-5 accent-marca" {...register('retornaAOrigem')} />
              Volta ao local de saída
            </label>
            <Controller
              control={control}
              name="modo"
              render={({ field }) => (
                <Opcoes
                  rotulo="Distância"
                  opcoes={[
                    { valor: 'mapa', nome: 'Calcular pelo mapa' },
                    { valor: 'manual', nome: 'Informar km' },
                  ]}
                  valor={field.value}
                  aoMudar={field.onChange}
                />
              )}
            />
            {valores.modo === 'manual' ? (
              <Campo
                rotulo="Km da viagem inteira"
                inputMode="decimal"
                sufixo="km"
                className="max-w-[14rem]"
                erro={errors.distanciaKm?.message}
                {...register('distanciaKm')}
              />
            ) : (
              mapaSimulado && (
                <Aviso tom="atencao">
                  O mapa está no modo simulado: as distâncias são aproximadas. Configure a chave do OpenRouteService
                  para rotas reais.
                </Aviso>
              )
            )}
          </Superficie>

          <Superficie className="grid gap-5 p-4 sm:p-5">
            <h2 className="text-lg font-bold">Combustível e observações</h2>
            {veiculoEscolhido ? (
              <div className="grid gap-4 sm:grid-cols-[1fr_12rem]">
                <Opcoes
                  rotulo={`Combustível do ${veiculoEscolhido.prefixo}`}
                  opcoes={aceitos.map((c) => ({ valor: c, nome: NOMES_COMBUSTIVEL[c] }))}
                  valor={valores.combustivel}
                  aoMudar={escolherCombustivel}
                />
                <Campo
                  rotulo={`Preço do litro de ${NOMES_COMBUSTIVEL[valores.combustivel].toLowerCase()}`}
                  prefixo="R$"
                  inputMode="decimal"
                  placeholder="6,29"
                  erro={errors.precoLitro?.message}
                  {...register('precoLitro')}
                />
              </div>
            ) : (
              <p className="text-sm text-grafite-suave">Escolha o veículo para ver os combustíveis que ele aceita.</p>
            )}
            <Campo
              rotulo="Observação"
              placeholder="Opcional: carga, contato no destino, motivo da viagem"
              erro={errors.observacao?.message}
              {...register('observacao')}
            />
          </Superficie>
        </div>

        <aside className="grid gap-4 lg:sticky lg:top-6" aria-label="Custo e gravação">
          {previa ? (
            <>
              <ReciboViagem viagem={previa} simulacao />
              <Botao type="submit" largo carregando={salvar.isPending}>
                {viagem ? 'Salvar alterações' : 'Agendar viagem'}
              </Botao>
              {salvar.isError && <AvisoDeErro erro={salvar.error} />}
            </>
          ) : (
            <>
              <Superficie className="p-4 text-sm text-grafite-suave">
                Calcule para ver a distância e o custo de combustível e desgaste antes de salvar. A agenda é conferida de
                novo na gravação.
              </Superficie>
              <Botao type="submit" largo carregando={simular.isPending}>
                Calcular custo
              </Botao>
              {simular.isError && <AvisoDeErro erro={simular.error} />}
            </>
          )}
        </aside>
      </form>
    </div>
  )
}
