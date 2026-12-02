import { createContext, useContext } from 'react'
import type { Entregador, Sessao } from '../types/api'

export interface ValorAutenticacao {
  entregador: Entregador | null
  entrar: (sessao: Sessao) => void
  sair: () => void
}

export const ContextoAutenticacao = createContext<ValorAutenticacao | null>(null)

export function useAutenticacao(): ValorAutenticacao {
  const valor = useContext(ContextoAutenticacao)
  if (!valor) throw new Error('useAutenticacao precisa estar dentro de <ProvedorAutenticacao>')
  return valor
}
