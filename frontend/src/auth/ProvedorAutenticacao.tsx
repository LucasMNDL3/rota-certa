import { useQueryClient } from '@tanstack/react-query'
import { useCallback, useEffect, useMemo, useState, type ReactNode } from 'react'
import { lerSessao, quandoSessaoExpirar, salvarSessao } from '../api/cliente'
import type { Entregador, Sessao } from '../types/api'
import { ContextoAutenticacao } from './contexto'

export function ProvedorAutenticacao({ children }: { children: ReactNode }) {
  const queryClient = useQueryClient()
  const [entregador, setEntregador] = useState<Entregador | null>(() => lerSessao()?.entregador ?? null)

  const sair = useCallback(() => {
    salvarSessao(null)
    queryClient.clear()
    setEntregador(null)
  }, [queryClient])

  useEffect(() => {
    quandoSessaoExpirar(sair)
  }, [sair])

  const entrar = useCallback((sessao: Sessao) => {
    salvarSessao(sessao)
    setEntregador(sessao.entregador)
  }, [])

  const valor = useMemo(() => ({ entregador, entrar, sair }), [entregador, entrar, sair])

  return <ContextoAutenticacao.Provider value={valor}>{children}</ContextoAutenticacao.Provider>
}
