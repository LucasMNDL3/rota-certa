import { useQueryClient } from '@tanstack/react-query'
import { useCallback, useEffect, useMemo, useState, type ReactNode } from 'react'
import { lerSessao, quandoSessaoExpirar, salvarSessao } from '../api/cliente'
import type { Administrador, Sessao } from '../types/api'
import { ContextoAutenticacao } from './contexto'

export function ProvedorAutenticacao({ children }: { children: ReactNode }) {
  const queryClient = useQueryClient()
  const [administrador, setAdministrador] = useState<Administrador | null>(() => lerSessao()?.administrador ?? null)

  const sair = useCallback(() => {
    salvarSessao(null)
    queryClient.clear()
    setAdministrador(null)
  }, [queryClient])

  useEffect(() => {
    quandoSessaoExpirar(sair)
  }, [sair])

  const entrar = useCallback((sessao: Sessao) => {
    salvarSessao(sessao)
    setAdministrador(sessao.administrador)
  }, [])

  const valor = useMemo(() => ({ administrador, entrar, sair }), [administrador, entrar, sair])

  return <ContextoAutenticacao.Provider value={valor}>{children}</ContextoAutenticacao.Provider>
}
