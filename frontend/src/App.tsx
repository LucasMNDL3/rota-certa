import { Navigate, createBrowserRouter } from 'react-router'
import { RotaProtegida } from './auth/RotaProtegida'
import { Layout } from './components/Layout'
import { Carregando } from './components/ui'
import { AgendaPage } from './features/agenda/AgendaPage'
import { EntrarPage } from './features/auth/EntrarPage'
import { MotoristaPage } from './features/motoristas/MotoristaPage'
import { MotoristasPage } from './features/motoristas/MotoristasPage'
import { PassageirosPage } from './features/passageiros/PassageirosPage'
import { VeiculosPage } from './features/veiculos/VeiculosPage'
import { FormViagemPage } from './features/viagens/FormViagemPage'
import { ViagemPage } from './features/viagens/ViagemPage'
import { PortariasPage } from './features/viagens/PortariasPage'
import { DisponibilidadePage } from './features/disponibilidade/DisponibilidadePage'

export const roteador = createBrowserRouter([
  { path: '/entrar', element: <EntrarPage /> },
  {
    element: <RotaProtegida />,
    children: [
      {
        element: <Layout />,
        children: [
          { index: true, element: <AgendaPage /> },
          { path: 'viagens', element: <PortariasPage /> },
          { path: 'disponibilidade', element: <DisponibilidadePage /> },
          { path: 'viagens/nova', element: <FormViagemPage /> },
          { path: 'viagens/:viagemId', element: <ViagemPage /> },
          { path: 'viagens/:viagemId/editar', element: <FormViagemPage /> },
          { path: 'veiculos', element: <VeiculosPage /> },
          { path: 'motoristas', element: <MotoristasPage /> },
          { path: 'motoristas/:motoristaId', element: <MotoristaPage /> },
          { path: 'passageiros', element: <PassageirosPage /> },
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
