/**
 * Tipos que espelham os DTOs da API (backend/src/main/java/.../adaptador/web).
 * Valores monetários e medidas chegam como number e são só exibidos: quem calcula é o backend.
 * Horários (saída, retorno) chegam em ISO-8601 UTC; datas civis, como "AAAA-MM-DD".
 */

export type TipoCombustivel = 'GASOLINA' | 'ETANOL' | 'DIESEL' | 'GNV'
export type TipoVeiculo = 'CARRO' | 'CAMINHONETE' | 'VAN' | 'CAMINHAO' | 'GUINCHO'
export type CategoriaCnh = 'A' | 'B' | 'C' | 'D' | 'E' | 'AB' | 'AC' | 'AD' | 'AE'
export type CategoriaCnhVeiculo = 'B' | 'C' | 'D' | 'E'
export type TipoAfastamento = 'FERIAS' | 'ATESTADO' | 'FOLGA' | 'LICENCA' | 'OUTRO'
export type ModoDistancia = 'ROTA_CALCULADA' | 'MANUAL'
export type SituacaoViagem = 'AGENDADA' | 'EM_ANDAMENTO' | 'CONCLUIDA' | 'CANCELADA'
export type Recurso = 'VEICULO' | 'MOTORISTA' | 'PASSAGEIRO'
/** Por que o veículo está fora da escala sem viagem marcada */
export type MotivoIndisponibilidade = 'EM_USO' | 'MANUTENCAO'
export type CategoriaDespesa =
  | 'ALIMENTACAO'
  | 'HOSPEDAGEM'
  | 'PEDAGIO'
  | 'ESTACIONAMENTO'
  | 'MANUTENCAO'
  | 'LAVAGEM'
  | 'OUTROS'

export type Consumos = Partial<Record<TipoCombustivel, number>>

export interface Administrador {
  id: string
  nome: string
  email: string
}

export interface Sessao {
  token: string
  expiraEm: string
  administrador: Administrador
}

export interface Veiculo {
  id: string
  prefixo: string
  tipo: TipoVeiculo
  marca: string | null
  modelo: string | null
  ano: number | null
  placa: string | null
  /** Lugares para passageiros, sem contar o motorista */
  lugares: number
  /** Categoria mínima de CNH para dirigir */
  categoriaCnh: CategoriaCnhVeiculo
  consumos: Consumos
  /** Média de desgaste por km do tipo do veículo */
  custoDesgastePorKm: number
  ativo: boolean
  /** Em uso fora da agenda ou em manutenção, marcado à mão. Nulo quando liberado ou depois da previsão. */
  indisponibilidade: Indisponibilidade | null
}

export interface Indisponibilidade {
  motivo: MotivoIndisponibilidade
  desde: string
  /** Previsão de liberação; nula = até ser liberado à mão */
  ate: string | null
}

export interface VeiculoEntrada {
  prefixo: string
  tipo: TipoVeiculo
  marca: string | null
  modelo: string | null
  ano: number | null
  placa: string | null
  lugares: number
  categoriaCnh: CategoriaCnhVeiculo
  consumos: Consumos
}

export interface Motorista {
  id: string
  nome: string
  telefone: string | null
  categoriaCnh: CategoriaCnh
  validadeCnh: string
  ativo: boolean
  /** Veículo que o motorista costuma usar, escolhido pelo administrador */
  veiculoPreferidoId: string | null
  /** Veículo ativo com mais viagens do motorista nos últimos 90 dias */
  veiculoMaisUsadoId: string | null
}

export interface MotoristaEntrada {
  nome: string
  telefone: string | null
  categoriaCnh: CategoriaCnh
  validadeCnh: string
}

export interface Afastamento {
  id: string
  motoristaId: string
  tipo: TipoAfastamento
  /** Primeiro dia afastado */
  inicio: string
  /** Último dia afastado (inclusive) */
  fim: string
  observacao: string | null
}

export interface AfastamentoEntrada {
  tipo: TipoAfastamento
  inicio: string
  fim: string
  observacao: string | null
}

export interface Passageiro {
  id: string
  nome: string
  documento: string | null
  telefone: string | null
  ativo: boolean
}

export interface PassageiroEntrada {
  nome: string
  documento: string | null
  telefone: string | null
}

export interface Local {
  endereco: string
  latitude: number | null
  longitude: number | null
}

export interface Despesa {
  id: string
  viagemId: string
  categoria: CategoriaDespesa
  descricao: string | null
  valor: number
  registradaEm: string
}

export interface DespesaEntrada {
  categoria: CategoriaDespesa
  descricao: string | null
  valor: number
}

export interface CustosViagem {
  combustivel: number
  desgaste: number
  despesas: number
  total: number
  custoPorKm: number
  /** Nulo quando a viagem não leva passageiros */
  custoPorPassageiro: number | null
}

export interface Viagem {
  id: string
  /** Número do documento que autoriza a viagem */
  portaria: string | null
  situacao: SituacaoViagem
  saida: string
  retorno: string
  veiculo: {
    id: string
    prefixo: string
    tipo: TipoVeiculo
    modelo: string | null
    placa: string | null
    lugares: number
    categoriaCnh: CategoriaCnhVeiculo
  }
  motorista: { id: string; nome: string; telefone: string | null }
  passageiros: { id: string; nome: string; documento: string | null; telefone: string | null }[]
  origem: Local
  destinos: Local[]
  retornaAOrigem: boolean
  distanciaKm: number
  duracaoMinutos: number | null
  modoDistancia: ModoDistancia
  combustivel: TipoCombustivel
  precoLitro: number
  consumoKmPorLitro: number
  litros: number
  custoDesgasteKm: number
  custos: CustosViagem
  despesas: Despesa[]
  observacao: string | null
  motivoCancelamento: string | null
  canceladaEm: string | null
  criadaEm: string
}

export interface ViagemEntrada {
  veiculoId: string
  motoristaId: string
  passageiroIds: string[]
  saida: string
  retorno: string
  origem: string
  destinos: string[]
  retornaAOrigem: boolean
  /** Nulo = calcular pelo mapa */
  distanciaKm: number | null
  combustivel: TipoCombustivel
  precoLitro: number
  observacao: string | null
  portaria: string | null
}

/** Quem está ocupado num horário, e por quê */
export interface Ocupacao {
  recurso: Recurso
  recursoId: string
  /** Nulo quando o motivo é um afastamento ou um veículo em uso ou em manutenção marcado à mão */
  viagemId: string | null
  motivo: string
}

export interface Choque {
  recurso: Recurso
  recursoId: string
  viagemId: string | null
  mensagem: string
}

export interface ResumoDeCustos {
  viagens: number
  km: number
  passageiros: number
  combustivel: number
  desgaste: number
  despesas: number
  total: number
  custoPorKm: number
}

export interface ResumoPeriodo {
  de: string
  ate: string
  total: ResumoDeCustos
  porVeiculo: { veiculoId: string; resumo: ResumoDeCustos }[]
  porMotorista: { motoristaId: string; resumo: ResumoDeCustos }[]
  porDia: { data: string; resumo: ResumoDeCustos }[]
}

export interface SugestaoEndereco {
  endereco: string
  latitude: number
  longitude: number
}

export interface ProvedorMapa {
  nome: string
  simulado: boolean
}

/** Corpo de erro no formato Problem Details (RFC 9457) */
export interface Problema {
  title?: string
  status?: number
  detail?: string
  erros?: Record<string, string>
  choques?: Choque[]
}
