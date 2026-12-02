/**
 * Tipos que espelham os DTOs da API (backend/src/main/java/.../adaptador/web).
 * Valores monetários e medidas chegam como number e são só exibidos: quem calcula é o backend.
 */

export type TipoCombustivel = 'GASOLINA' | 'ETANOL' | 'DIESEL' | 'GNV'
export type TipoVeiculo = 'MOTO' | 'CARRO'
export type ModoDistancia = 'ROTA_CALCULADA' | 'MANUAL'
export type CategoriaDespesa =
  | 'ALIMENTACAO'
  | 'MANUTENCAO'
  | 'PEDAGIO'
  | 'ESTACIONAMENTO'
  | 'LAVAGEM'
  | 'CELULAR_INTERNET'
  | 'OUTROS'

export type Consumos = Partial<Record<TipoCombustivel, number>>

export interface Entregador {
  id: string
  nome: string
  email: string
}

export interface Sessao {
  token: string
  expiraEm: string
  entregador: Entregador
}

/** Algo que o veículo gasta com o uso (pneus, óleo, desvalorização...). */
export interface ItemDesgaste {
  nome: string
  custo: number
  durabilidadeKm: number
}

export interface ItemDesgasteResposta extends ItemDesgaste {
  custoPorKm: number
}

export interface Veiculo {
  id: string
  apelido: string
  tipo: TipoVeiculo
  marca: string | null
  modelo: string | null
  ano: number | null
  placa: string | null
  consumos: Consumos
  itensDesgaste: ItemDesgasteResposta[]
  /** Soma do custo por km dos itens de desgaste (RN16) */
  custoDesgastePorKm: number
  ativo: boolean
}

export interface VeiculoEntrada {
  apelido: string
  tipo: TipoVeiculo
  marca?: string | null
  modelo?: string | null
  ano?: number | null
  placa?: string | null
  consumos: Consumos
  itensDesgaste?: ItemDesgaste[]
}

export interface Jornada {
  id: string
  data: string
  veiculoPadraoId: string | null
  combustivel: TipoCombustivel
  precoLitro: number
  observacao: string | null
}

export interface JornadaEntrada {
  data: string
  veiculoPadraoId?: string | null
  combustivel: TipoCombustivel
  precoLitro: number
  observacao?: string | null
}

export interface Ponto {
  endereco: string | null
  latitude: number | null
  longitude: number | null
}

export interface Corrida {
  /** Nulo nas simulações */
  id: string | null
  jornadaId: string
  veiculoId: string
  origem: Ponto | null
  destino: Ponto | null
  distanciaKm: number
  duracaoMinutos: number | null
  modoDistancia: ModoDistancia
  combustivel: TipoCombustivel
  precoLitro: number
  consumoKmPorLitro: number
  litros: number
  custoCombustivel: number
  custoDesgasteKm: number
  custoDesgaste: number
  /** Combustível + desgaste */
  custoTotal: number
  valorRecebido: number | null
  saldo: number
  plataforma: string | null
  observacao: string | null
  registradaEm: string
}

export interface CorridaEntrada {
  veiculoId?: string | null
  origem?: string | null
  destino?: string | null
  distanciaKm?: number | null
  valorRecebido?: number | null
  plataforma?: string | null
  observacao?: string | null
}

export interface DetalhesCorridaEntrada {
  valorRecebido: number | null
  plataforma: string | null
  observacao: string | null
}

export interface Despesa {
  id: string
  jornadaId: string
  categoria: CategoriaDespesa
  descricao: string | null
  valor: number
  registradaEm: string
}

export interface DespesaEntrada {
  categoria: CategoriaDespesa
  descricao?: string | null
  valor: number
}

export interface ResumoFinanceiro {
  quantidadeCorridas: number
  distanciaKm: number
  duracaoMinutos: number
  litros: number
  custoCombustivel: number
  custoDesgaste: number
  despesas: number
  despesasPorCategoria: Partial<Record<CategoriaDespesa, number>>
  custoTotal: number
  ganhos: number
  lucroLiquido: number
  custoPorKm: number | null
  ganhoPorKm: number | null
}

export interface ResumoJornada {
  jornadaId: string
  data: string
  combustivel: TipoCombustivel
  precoLitro: number
  resumo: ResumoFinanceiro
}

export interface ResumoDia {
  data: string
  jornadaId: string
  resumo: ResumoFinanceiro
}

export interface ResumoPeriodo {
  de: string
  ate: string
  diasTrabalhados: number
  total: ResumoFinanceiro
  dias: ResumoDia[]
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

/** Corpo de erro no formato Problem Details (RFC 9457). */
export interface Problema {
  title?: string
  status?: number
  detail?: string
  erros?: Record<string, string>
}
