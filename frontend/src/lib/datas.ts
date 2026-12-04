/** Datas no formato "AAAA-MM-DD", sempre no fuso de Brasília, que é o da API. */

const formatoIso = new Intl.DateTimeFormat('en-CA', {
  timeZone: 'America/Sao_Paulo',
  year: 'numeric',
  month: '2-digit',
  day: '2-digit',
})

export function hojeIso(agora: Date = new Date()): string {
  return formatoIso.format(agora)
}

export function somarDias(iso: string, dias: number): string {
  const data = new Date(`${iso}T12:00:00Z`)
  data.setUTCDate(data.getUTCDate() + dias)
  return data.toISOString().slice(0, 10)
}

export type Periodo = '7d' | '30d' | 'mes' | 'mes-passado'

export const NOMES_PERIODO: Record<Periodo, string> = {
  '7d': '7 dias',
  '30d': '30 dias',
  mes: 'Este mês',
  'mes-passado': 'Mês passado',
}

export function intervaloDoPeriodo(periodo: Periodo, hoje: string = hojeIso()): { de: string; ate: string } {
  switch (periodo) {
    case '7d':
      return { de: somarDias(hoje, -6), ate: hoje }
    case '30d':
      return { de: somarDias(hoje, -29), ate: hoje }
    case 'mes':
      return { de: `${hoje.slice(0, 8)}01`, ate: hoje }
    case 'mes-passado': {
      const ultimoDiaMesPassado = somarDias(`${hoje.slice(0, 8)}01`, -1)
      return { de: `${ultimoDiaMesPassado.slice(0, 8)}01`, ate: ultimoDiaMesPassado }
    }
  }
}

/* ---------- Data e hora no fuso de Brasília ---------- */

/**
 * Brasília não tem horário de verão desde 2019: o deslocamento é sempre -03:00.
 * Assim um "10/12 às 07:00" digitado no formulário vira o instante exato, qualquer que seja
 * o fuso do computador de quem usa.
 */
const DESLOCAMENTO_BRASILIA = '-03:00'

/** "2026-12-10" + "07:00" (horário de Brasília) → "2026-12-10T10:00:00.000Z" */
export function paraInstante(data: string, hora: string): string {
  return new Date(`${data}T${hora}:00${DESLOCAMENTO_BRASILIA}`).toISOString()
}

const partesBrasilia = new Intl.DateTimeFormat('en-CA', {
  timeZone: 'America/Sao_Paulo',
  year: 'numeric',
  month: '2-digit',
  day: '2-digit',
  hour: '2-digit',
  minute: '2-digit',
  hourCycle: 'h23',
})

/** Instante UTC → data e hora como aparecem em Brasília: { data: "2026-12-10", hora: "07:00" } */
export function dataEHora(instante: string): { data: string; hora: string } {
  const partes = Object.fromEntries(partesBrasilia.formatToParts(new Date(instante)).map((p) => [p.type, p.value]))
  return { data: `${partes.year}-${partes.month}-${partes.day}`, hora: `${partes.hour}:${partes.minute}` }
}

/** Segunda-feira da semana do dia informado. */
export function inicioDaSemana(iso: string): string {
  const diaDaSemana = new Date(`${iso}T12:00:00Z`).getUTCDay() // 0 = domingo
  return somarDias(iso, diaDaSemana === 0 ? -6 : 1 - diaDaSemana)
}

/** Os sete dias (segunda a domingo) a partir da segunda-feira informada. */
export function diasDaSemana(segunda: string): string[] {
  return Array.from({ length: 7 }, (_, indice) => somarDias(segunda, indice))
}

/** Meia-noite (Brasília) do dia, em milissegundos. */
export const inicioDoDia = (iso: string) => new Date(`${iso}T00:00:00${DESLOCAMENTO_BRASILIA}`).getTime()
