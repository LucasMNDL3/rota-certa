import '@fontsource-variable/archivo/wdth.css'
import './index.css'

import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
import { RouterProvider } from 'react-router'
import { ErroApi } from './api/cliente'
import { roteador } from './App'
import { ProvedorAutenticacao } from './auth/ProvedorAutenticacao'

const queryClient = new QueryClient({
  defaultOptions: {
    queries: {
      staleTime: 30_000,
      // Só repete em falha de rede ou erro do servidor; erros 4xx não mudam tentando de novo
      retry: (tentativas, erro) => erro instanceof ErroApi && (erro.status === 0 || erro.status >= 500) && tentativas < 2,
    },
  },
})

createRoot(document.getElementById('root')!).render(
  <StrictMode>
    <QueryClientProvider client={queryClient}>
      <ProvedorAutenticacao>
        <RouterProvider router={roteador} />
      </ProvedorAutenticacao>
    </QueryClientProvider>
  </StrictMode>,
)
