import { Navigate, Outlet, useLocation } from 'react-router'
import { useAutenticacao } from './contexto'

/** Só renderiza as rotas filhas para quem está autenticado. */
export function RotaProtegida() {
  const { entregador } = useAutenticacao()
  const local = useLocation()

  if (!entregador) {
    return <Navigate to="/entrar" replace state={{ voltarPara: local.pathname }} />
  }
  return <Outlet />
}
