import { Navigate, createBrowserRouter } from 'react-router'
import { RotaProtegida } from './auth/RotaProtegida'
import { Layout } from './components/Layout'
import { Carregando } from './components/ui'
import { CriarContaPage } from './features/auth/CriarContaPage'
import { EntrarPage } from './features/auth/EntrarPage'
import { NovaCorridaPage } from './features/corridas/NovaCorridaPage'
import { HojePage } from './features/hoje/HojePage'
import { JornadaPage } from './features/jornadas/JornadaPage'
import { JornadasPage } from './features/jornadas/JornadasPage'
import { VeiculosPage } from './features/veiculos/VeiculosPage'

export const roteador = createBrowserRouter([
  { path: '/entrar', element: <EntrarPage /> },
  { path: '/criar-conta', element: <CriarContaPage /> },
  {
    element: <RotaProtegida />,
    children: [
      {
        element: <Layout />,
        children: [
          { index: true, element: <HojePage /> },
          { path: 'jornadas', element: <JornadasPage /> },
          { path: 'jornadas/:jornadaId', element: <JornadaPage /> },
          { path: 'jornadas/:jornadaId/corridas/nova', element: <NovaCorridaPage /> },
          { path: 'veiculos', element: <VeiculosPage /> },
          {
            // Carregada sob demanda: a biblioteca de gráficos é a maior dependência do app
            path: 'relatorios',
            lazy: async () => ({ Component: (await import('./features/relatorios/RelatoriosPage')).RelatoriosPage }),
            HydrateFallback: Carregando,
          },
        ],
      },
    ],
  },
  { path: '*', element: <Navigate to="/" replace /> },
])
