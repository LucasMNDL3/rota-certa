import { useQuery } from '@tanstack/react-query'
import { ChevronLeft } from 'lucide-react'
import { Link, useParams } from 'react-router'
import { mensagemDeErro } from '../../api/cliente'
import { api, chaves } from '../../api/endpoints'
import { Aviso, Carregando } from '../../components/ui'
import { JornadaDetalhe } from './JornadaDetalhe'

export function JornadaPage() {
  const { jornadaId = '' } = useParams()
  const jornada = useQuery({ queryKey: chaves.jornada(jornadaId), queryFn: () => api.jornadas.buscar(jornadaId) })

  return (
    <div>
      <Link to="/jornadas" className="mb-2 inline-flex min-h-11 items-center gap-1 font-semibold text-asfalto-suave hover:text-asfalto">
        <ChevronLeft className="size-5" aria-hidden="true" />
        Jornadas
      </Link>
      {jornada.isPending ? (
        <Carregando />
      ) : jornada.isError ? (
        <Aviso>{mensagemDeErro(jornada.error)}</Aviso>
      ) : (
        <JornadaDetalhe jornada={jornada.data} />
      )}
    </div>
  )
}
