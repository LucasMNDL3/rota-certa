import type {
  Corrida,
  CorridaEntrada,
  DetalhesCorridaEntrada,
  Despesa,
  DespesaEntrada,
  Entregador,
  Jornada,
  JornadaEntrada,
  ProvedorMapa,
  ResumoJornada,
  ResumoPeriodo,
  Sessao,
  SugestaoEndereco,
  Veiculo,
  VeiculoEntrada,
} from '../types/api'
import { requisitar } from './cliente'

/** Uma função por endpoint da API. Documentação completa em /swagger-ui.html no backend. */
export const api = {
  auth: {
    registrar: (dados: { nome: string; email: string; senha: string }) =>
      requisitar<Sessao>('/auth/registro', 'POST', dados),
    entrar: (dados: { email: string; senha: string }) => requisitar<Sessao>('/auth/login', 'POST', dados),
    conta: () => requisitar<Entregador>('/conta'),
  },

  veiculos: {
    listar: (incluirInativos = false) => requisitar<Veiculo[]>(`/veiculos?incluirInativos=${incluirInativos}`),
    cadastrar: (dados: VeiculoEntrada) => requisitar<Veiculo>('/veiculos', 'POST', dados),
    atualizar: (id: string, dados: VeiculoEntrada) => requisitar<Veiculo>(`/veiculos/${id}`, 'PUT', dados),
    desativar: (id: string) => requisitar<void>(`/veiculos/${id}`, 'DELETE'),
    reativar: (id: string) => requisitar<Veiculo>(`/veiculos/${id}/reativacao`, 'POST'),
  },

  jornadas: {
    listar: (de: string, ate: string) => requisitar<Jornada[]>(`/jornadas?de=${de}&ate=${ate}`),
    buscar: (id: string) => requisitar<Jornada>(`/jornadas/${id}`),
    abrir: (dados: JornadaEntrada) => requisitar<Jornada>('/jornadas', 'POST', dados),
    atualizar: (id: string, dados: JornadaEntrada) => requisitar<Jornada>(`/jornadas/${id}`, 'PUT', dados),
    excluir: (id: string) => requisitar<void>(`/jornadas/${id}`, 'DELETE'),
  },

  corridas: {
    listar: (jornadaId: string) => requisitar<Corrida[]>(`/jornadas/${jornadaId}/corridas`),
    registrar: (jornadaId: string, dados: CorridaEntrada) =>
      requisitar<Corrida>(`/jornadas/${jornadaId}/corridas`, 'POST', dados),
    simular: (jornadaId: string, dados: CorridaEntrada) =>
      requisitar<Corrida>(`/jornadas/${jornadaId}/corridas/simulacao`, 'POST', dados),
    atualizarDetalhes: (jornadaId: string, id: string, dados: DetalhesCorridaEntrada) =>
      requisitar<Corrida>(`/jornadas/${jornadaId}/corridas/${id}`, 'PATCH', dados),
    excluir: (jornadaId: string, id: string) => requisitar<void>(`/jornadas/${jornadaId}/corridas/${id}`, 'DELETE'),
  },

  despesas: {
    listar: (jornadaId: string) => requisitar<Despesa[]>(`/jornadas/${jornadaId}/despesas`),
    registrar: (jornadaId: string, dados: DespesaEntrada) =>
      requisitar<Despesa>(`/jornadas/${jornadaId}/despesas`, 'POST', dados),
    excluir: (jornadaId: string, id: string) => requisitar<void>(`/jornadas/${jornadaId}/despesas/${id}`, 'DELETE'),
  },

  relatorios: {
    jornada: (jornadaId: string) => requisitar<ResumoJornada>(`/relatorios/jornadas/${jornadaId}`),
    periodo: (de: string, ate: string) => requisitar<ResumoPeriodo>(`/relatorios/periodo?de=${de}&ate=${ate}`),
  },

  mapa: {
    sugestoes: (texto: string) =>
      requisitar<SugestaoEndereco[]>(`/mapa/sugestoes?texto=${encodeURIComponent(texto)}`),
    provedor: () => requisitar<ProvedorMapa>('/mapa/provedor'),
  },
}

/** Chaves do TanStack Query. Centralizadas para invalidar o cache sem erro de digitação. */
export const chaves = {
  veiculos: (incluirInativos = false) => ['veiculos', { incluirInativos }] as const,
  todosVeiculos: ['veiculos'] as const,
  jornadas: (de: string, ate: string) => ['jornadas', de, ate] as const,
  jornada: (id: string) => ['jornada', id] as const,
  todasJornadas: ['jornadas'] as const,
  corridas: (jornadaId: string) => ['corridas', jornadaId] as const,
  despesas: (jornadaId: string) => ['despesas', jornadaId] as const,
  resumoJornada: (jornadaId: string) => ['resumo-jornada', jornadaId] as const,
  periodo: (de: string, ate: string) => ['periodo', de, ate] as const,
  todosPeriodos: ['periodo'] as const,
  sugestoes: (texto: string) => ['sugestoes', texto] as const,
  provedor: ['provedor-mapa'] as const,
}
