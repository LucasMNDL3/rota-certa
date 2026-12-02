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
