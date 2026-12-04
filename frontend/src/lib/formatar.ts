import type { CategoriaDespesa, SituacaoViagem, TipoAfastamento, TipoCombustivel, TipoVeiculo } from '../types/api'

const moeda = new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' })
const umaCasa = new Intl.NumberFormat('pt-BR', { minimumFractionDigits: 1, maximumFractionDigits: 1 })
const duasCasas = new Intl.NumberFormat('pt-BR', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
const tresCasas = new Intl.NumberFormat('pt-BR', { minimumFractionDigits: 3, maximumFractionDigits: 3 })
const ateDuasCasas = new Intl.NumberFormat('pt-BR', { maximumFractionDigits: 2 })
/** Postos usam 2 ou 3 casas (R$ 6,29 ou R$ 6,299): mostra a terceira só quando existe. */
const precoBomba = new Intl.NumberFormat('pt-BR', { minimumFractionDigits: 2, maximumFractionDigits: 3 })

export const formatarMoeda = (valor: number | null | undefined) => moeda.format(valor ?? 0)
export const formatarKm = (valor: number) => `${umaCasa.format(valor)} km`
export const formatarLitros = (valor: number) => `${tresCasas.format(valor)} L`
export const formatarPrecoLitro = (valor: number) => `R$ ${precoBomba.format(valor)}`
export const formatarConsumo = (valor: number) => ateDuasCasas.format(valor)
const custoPorKm = new Intl.NumberFormat('pt-BR', { minimumFractionDigits: 2, maximumFractionDigits: 4 })
/** Custo por km com até 4 casas, como o backend calcula: "R$ 0,1875/km". */
export const formatarCustoPorKm = (valor: number) => `R$ ${custoPorKm.format(valor)}/km`

export const formatarDecimal = (valor: number) => duasCasas.format(valor)

/** Converte texto digitado no padrão brasileiro ("6,29") em número. Vazio ou inválido vira NaN. */
export function lerDecimal(texto: string | null | undefined): number {
  if (texto == null) return Number.NaN
  const limpo = texto.trim().replace(/\s/g, '').replace('R$', '')
  if (limpo === '') return Number.NaN
  // "1.234,56" → "1234.56"; "6,29" → "6.29"; "6.29" continua "6.29"
  const normalizado = limpo.includes(',') ? limpo.replace(/\./g, '').replace(',', '.') : limpo
  return /^-?\d+(\.\d+)?$/.test(normalizado) ? Number(normalizado) : Number.NaN
}

/** Converte número para o texto que aparece num campo de formulário ("6,29"). */
export function paraCampo(valor: number | null | undefined): string {
  return valor == null ? '' : String(valor).replace('.', ',')
}

export function formatarDuracao(minutos: number): string {
  if (minutos < 60) return `${minutos} min`
  const horas = Math.floor(minutos / 60)
  const resto = minutos % 60
  return resto === 0 ? `${horas} h` : `${horas} h ${String(resto).padStart(2, '0')} min`
}

/** Datas da API chegam como "AAAA-MM-DD" e são tratadas como dia civil, sem fuso. */
function dataCivil(iso: string): Date {
  return new Date(`${iso}T12:00:00Z`)
}

const dataLonga = new Intl.DateTimeFormat('pt-BR', { weekday: 'long', day: 'numeric', month: 'long', timeZone: 'UTC' })
const dataCurta = new Intl.DateTimeFormat('pt-BR', { weekday: 'short', day: '2-digit', month: 'short', timeZone: 'UTC' })
const diaMes = new Intl.DateTimeFormat('pt-BR', { day: '2-digit', month: '2-digit', timeZone: 'UTC' })

const primeiraMaiuscula = (texto: string) => texto.charAt(0).toUpperCase() + texto.slice(1)

export const formatarDataLonga = (iso: string) => primeiraMaiuscula(dataLonga.format(dataCivil(iso)))
export const formatarDataCurta = (iso: string) => primeiraMaiuscula(dataCurta.format(dataCivil(iso)).replace(/\./g, ''))
export const formatarDiaMes = (iso: string) => diaMes.format(dataCivil(iso))

export const NOMES_COMBUSTIVEL: Record<TipoCombustivel, string> = {
  GASOLINA: 'Gasolina',
  ETANOL: 'Etanol',
  DIESEL: 'Diesel',
  GNV: 'GNV',
}

export const UNIDADE_CONSUMO: Record<TipoCombustivel, string> = {
  GASOLINA: 'km/l',
  ETANOL: 'km/l',
  DIESEL: 'km/l',
  GNV: 'km/m³',
}

export const NOMES_TIPO_VEICULO: Record<TipoVeiculo, string> = {
  CARRO: 'Carro',
  CAMINHONETE: 'Caminhonete',
  VAN: 'Van',
  CAMINHAO: 'Caminhão',
  GUINCHO: 'Guincho',
}

export const NOMES_CATEGORIA: Record<CategoriaDespesa, string> = {
  ALIMENTACAO: 'Alimentação',
  HOSPEDAGEM: 'Hospedagem',
  PEDAGIO: 'Pedágio',
  ESTACIONAMENTO: 'Estacionamento',
  MANUTENCAO: 'Manutenção',
  LAVAGEM: 'Lavagem',
  OUTROS: 'Outros',
}

export const NOMES_AFASTAMENTO: Record<TipoAfastamento, string> = {
  FERIAS: 'Férias',
  ATESTADO: 'Atestado',
  FOLGA: 'Folga',
  LICENCA: 'Licença',
  OUTRO: 'Outro motivo',
}

export const NOMES_SITUACAO: Record<SituacaoViagem, string> = {
  AGENDADA: 'Agendada',
  EM_ANDAMENTO: 'Em andamento',
  CONCLUIDA: 'Concluída',
  CANCELADA: 'Cancelada',
}

/* ---------- Horários (instantes UTC exibidos no fuso de Brasília) ---------- */

const FUSO = 'America/Sao_Paulo'
const hora = new Intl.DateTimeFormat('pt-BR', { hour: '2-digit', minute: '2-digit', timeZone: FUSO })
const diaMesFuso = new Intl.DateTimeFormat('pt-BR', { day: '2-digit', month: '2-digit', timeZone: FUSO })
const diaSemanaFuso = new Intl.DateTimeFormat('pt-BR', { weekday: 'short', timeZone: FUSO })

export const formatarHora = (instante: string) => hora.format(new Date(instante))

/** "Qua 10/12, 07:00" */
export function formatarDataHora(instante: string): string {
  const data = new Date(instante)
  const semana = primeiraMaiuscula(diaSemanaFuso.format(data).replace('.', ''))
  return `${semana} ${diaMesFuso.format(data)}, ${hora.format(data)}`
}

/** "10/12 07:00": a forma das colunas de saída e retorno, como na planilha. */
export const formatarDiaHora = (instante: string) => {
  const data = new Date(instante)
  return `${diaMesFuso.format(data)} ${hora.format(data)}`
}

/** "10/12, 07:00 às 18:00" no mesmo dia; "10/12 07:00 a 12/12 18:00" quando passa de um dia. */
export function formatarPeriodo(saida: string, retorno: string): string {
  const inicio = new Date(saida)
  const fim = new Date(retorno)
  const diaInicio = diaMesFuso.format(inicio)
  const diaFim = diaMesFuso.format(fim)
  if (diaInicio === diaFim) return `${diaInicio}, ${hora.format(inicio)} às ${hora.format(fim)}`
  return `${diaInicio} ${hora.format(inicio)} a ${diaFim} ${hora.format(fim)}`
}

/** "Anápolis, GO, Brasil (simulado)" → "Anápolis" */
export function nomeCurto(endereco: string): string {
  const semMarcador = endereco.replace(/\s*\(simulado\)$/, '')
  return semMarcador.split(',')[0].trim()
}

/** "Anápolis, Pirenópolis" */
export const descreverDestinos = (destinos: { endereco: string }[]) =>
  destinos.map((destino) => nomeCurto(destino.endereco)).join(', ')

/** "Rua 10, 250, Setor Oeste, Goiânia, GO, Brasil" → "Rua 10, 250" */
export function enderecoCurto(endereco: string | null | undefined): string | null {
  if (!endereco) return null
  const semMarcador = endereco.replace(/\s*\(simulado\)$/, '')
  return semMarcador.split(',').slice(0, 2).join(',').trim()
}
