import type {
  Administrador,
  Afastamento,
  AfastamentoEntrada,
  Despesa,
  DespesaEntrada,
  MotivoIndisponibilidade,
  Motorista,
  MotoristaEntrada,
  Ocupacao,
  Passageiro,
  PassageiroEntrada,
  ProvedorMapa,
  ResumoPeriodo,
  Sessao,
  SugestaoEndereco,
  Veiculo,
  VeiculoEntrada,
  Viagem,
  ViagemEntrada,
} from '../types/api'
import { requisitar } from './cliente'

export interface FiltroViagens {
  de: string
  ate: string
  veiculoId?: string
  motoristaId?: string
  passageiroId?: string
  incluirCanceladas?: boolean
}

const consulta = (parametros: Record<string, string | boolean | undefined | null>) => {
  const busca = new URLSearchParams()
  for (const [chave, valor] of Object.entries(parametros)) {
    if (valor !== undefined && valor !== null && valor !== '') busca.set(chave, String(valor))
  }
  return busca.toString()
}

/** Uma função por endpoint da API. Documentação completa em /swagger-ui.html no backend. */
export const api = {
  auth: {
    entrar: (dados: { email: string; senha: string }) => requisitar<Sessao>('/auth/login', 'POST', dados),
    conta: () => requisitar<Administrador>('/conta'),
  },

  veiculos: {
    listar: (incluirInativos = false) => requisitar<Veiculo[]>(`/veiculos?incluirInativos=${incluirInativos}`),
    cadastrar: (dados: VeiculoEntrada) => requisitar<Veiculo>('/veiculos', 'POST', dados),
    atualizar: (id: string, dados: VeiculoEntrada) => requisitar<Veiculo>(`/veiculos/${id}`, 'PUT', dados),
    desativar: (id: string) => requisitar<void>(`/veiculos/${id}`, 'DELETE'),
    reativar: (id: string) => requisitar<Veiculo>(`/veiculos/${id}/reativacao`, 'POST'),
    /** Sem motivo, libera o veículo; a previsão é opcional */
    alterarSituacao: (id: string, motivo: MotivoIndisponibilidade | null, previsao: string | null = null) =>
      requisitar<Veiculo>(`/veiculos/${id}/situacao`, 'PUT', { motivo, previsao }),
  },

  motoristas: {
    listar: (incluirInativos = false) => requisitar<Motorista[]>(`/motoristas?incluirInativos=${incluirInativos}`),
    buscar: (id: string) => requisitar<Motorista>(`/motoristas/${id}`),
    cadastrar: (dados: MotoristaEntrada) => requisitar<Motorista>('/motoristas', 'POST', dados),
    atualizar: (id: string, dados: MotoristaEntrada) => requisitar<Motorista>(`/motoristas/${id}`, 'PUT', dados),
    desativar: (id: string) => requisitar<void>(`/motoristas/${id}`, 'DELETE'),
    reativar: (id: string) => requisitar<Motorista>(`/motoristas/${id}/reativacao`, 'POST'),
    definirVeiculoPreferido: (id: string, veiculoId: string | null) =>
      requisitar<Motorista>(`/motoristas/${id}/veiculo-preferido`, 'PUT', { veiculoId }),
  },

  afastamentos: {
    doMotorista: (motoristaId: string) => requisitar<Afastamento[]>(`/motoristas/${motoristaId}/afastamentos`),
    noPeriodo: (de: string, ate: string) => requisitar<Afastamento[]>(`/afastamentos?${consulta({ de, ate })}`),
    registrar: (motoristaId: string, dados: AfastamentoEntrada) =>
      requisitar<Afastamento>(`/motoristas/${motoristaId}/afastamentos`, 'POST', dados),
    atualizar: (motoristaId: string, id: string, dados: AfastamentoEntrada) =>
      requisitar<Afastamento>(`/motoristas/${motoristaId}/afastamentos/${id}`, 'PUT', dados),
    excluir: (motoristaId: string, id: string) =>
      requisitar<void>(`/motoristas/${motoristaId}/afastamentos/${id}`, 'DELETE'),
  },

  passageiros: {
    listar: (incluirInativos = false) => requisitar<Passageiro[]>(`/passageiros?incluirInativos=${incluirInativos}`),
    cadastrar: (dados: PassageiroEntrada) => requisitar<Passageiro>('/passageiros', 'POST', dados),
    atualizar: (id: string, dados: PassageiroEntrada) => requisitar<Passageiro>(`/passageiros/${id}`, 'PUT', dados),
    desativar: (id: string) => requisitar<void>(`/passageiros/${id}`, 'DELETE'),
    reativar: (id: string) => requisitar<Passageiro>(`/passageiros/${id}/reativacao`, 'POST'),
  },

  viagens: {
    listar: (filtro: FiltroViagens) => requisitar<Viagem[]>(`/viagens?${consulta({ ...filtro })}`),
    buscar: (id: string) => requisitar<Viagem>(`/viagens/${id}`),
    simular: (dados: ViagemEntrada) => requisitar<Viagem>('/viagens/simulacao', 'POST', dados),
    agendar: (dados: ViagemEntrada) => requisitar<Viagem>('/viagens', 'POST', dados),
    alterar: (id: string, dados: ViagemEntrada) => requisitar<Viagem>(`/viagens/${id}`, 'PUT', dados),
    cancelar: (id: string, motivo: string | null) =>
      requisitar<Viagem>(`/viagens/${id}/cancelamento`, 'POST', { motivo }),
    /** Troca veículo e/ou motorista direto na lista; o que vier nulo continua como está */
    trocarEscala: (id: string, escala: { veiculoId?: string; motoristaId?: string }) =>
      requisitar<Viagem>(`/viagens/${id}/escala`, 'PATCH', escala),
    /** O veículo voltou agora: encerra a viagem em andamento */
    registrarRetorno: (id: string) => requisitar<Viagem>(`/viagens/${id}/retorno`, 'POST'),
    proximaPortaria: () => requisitar<{ portaria: string }>('/viagens/proxima-portaria'),
    excluir: (id: string) => requisitar<void>(`/viagens/${id}`, 'DELETE'),
    disponibilidade: (saida: string, retorno: string, ignorar?: string) =>
      requisitar<Ocupacao[]>(`/viagens/disponibilidade?${consulta({ saida, retorno, ignorar })}`),
  },

  despesas: {
    registrar: (viagemId: string, dados: DespesaEntrada) =>
      requisitar<Despesa>(`/viagens/${viagemId}/despesas`, 'POST', dados),
    excluir: (viagemId: string, id: string) => requisitar<void>(`/viagens/${viagemId}/despesas/${id}`, 'DELETE'),
  },

  relatorios: {
    periodo: (de: string, ate: string) => requisitar<ResumoPeriodo>(`/relatorios/periodo?${consulta({ de, ate })}`),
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
  motoristas: (incluirInativos = false) => ['motoristas', { incluirInativos }] as const,
  motorista: (id: string) => ['motorista', id] as const,
  todosMotoristas: ['motoristas'] as const,
  afastamentosDoMotorista: (id: string) => ['afastamentos', 'motorista', id] as const,
  afastamentosNoPeriodo: (de: string, ate: string) => ['afastamentos', 'periodo', de, ate] as const,
  todosAfastamentos: ['afastamentos'] as const,
  passageiros: (incluirInativos = false) => ['passageiros', { incluirInativos }] as const,
  todosPassageiros: ['passageiros'] as const,
  viagens: (filtro: FiltroViagens) => ['viagens', filtro] as const,
  viagem: (id: string) => ['viagem', id] as const,
  todasViagens: ['viagens'] as const,
  disponibilidade: (saida: string, retorno: string, ignorar?: string) =>
    ['disponibilidade', saida, retorno, ignorar ?? null] as const,
  proximaPortaria: ['proxima-portaria'] as const,
  periodo: (de: string, ate: string) => ['periodo', de, ate] as const,
  todosPeriodos: ['periodo'] as const,
  sugestoes: (texto: string) => ['sugestoes', texto] as const,
  provedor: ['provedor-mapa'] as const,
}
