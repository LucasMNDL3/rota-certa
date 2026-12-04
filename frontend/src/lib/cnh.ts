import type { CategoriaCnh, CategoriaCnhVeiculo, TipoVeiculo } from '../types/api'

/**
 * Regras de CNH do backend (RN11), repetidas aqui só para avisar antes de salvar.
 * Para carros, caminhões e vans as categorias formam uma escada: B < C < D < E,
 * e cada degrau dirige os de baixo. A letra A (moto) não conta.
 */
const DEGRAU: Record<CategoriaCnh, number> = { A: 0, B: 1, C: 2, D: 3, E: 4, AB: 1, AC: 2, AD: 3, AE: 4 }

export const cnhCobre = (motorista: CategoriaCnh, exigida: CategoriaCnhVeiculo) => DEGRAU[motorista] >= DEGRAU[exigida]

/** Mais de 8 lugares para passageiros exige D (CTB, art. 143). */
export const LUGARES_MAXIMO_SEM_D = 8

/** Sugestões ao escolher o tipo no cadastro; o administrador pode ajustar. */
export const SUGESTAO_POR_TIPO: Record<TipoVeiculo, { lugares: number; categoriaCnh: CategoriaCnhVeiculo }> = {
  CARRO: { lugares: 4, categoriaCnh: 'B' },
  CAMINHONETE: { lugares: 4, categoriaCnh: 'B' },
  VAN: { lugares: 15, categoriaCnh: 'D' },
  CAMINHAO: { lugares: 2, categoriaCnh: 'C' },
  GUINCHO: { lugares: 2, categoriaCnh: 'C' },
}

/** A CNH vale até o fim do dia da validade. */
export const cnhVencidaEm = (validade: string, dia: string) => validade < dia
