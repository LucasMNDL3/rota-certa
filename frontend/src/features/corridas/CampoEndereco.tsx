import { useQuery } from '@tanstack/react-query'
import { MapPin } from 'lucide-react'
import { useId, useState, type KeyboardEvent } from 'react'
import { api, chaves } from '../../api/endpoints'
import { useAtraso } from '../../lib/useAtraso'
import type { SugestaoEndereco } from '../../types/api'

interface Props {
  rotulo: string
  valor: string
  aoMudar: (valor: string) => void
  erro?: string
  placeholder?: string
}

const MINIMO_CARACTERES = 3

/**
 * Campo de endereço com sugestões (combobox ARIA).
 * As sugestões vêm de /api/mapa/sugestoes com debounce, para economizar a cota da API de mapas.
 */
export function CampoEndereco({ rotulo, valor, aoMudar, erro, placeholder }: Props) {
  const id = useId()
  const idLista = `${id}-sugestoes`
  const [aberto, setAberto] = useState(false)
  const [ativo, setAtivo] = useState(-1)
  const textoAtrasado = useAtraso(valor.trim(), 350)
  const habilitado = aberto && textoAtrasado.length >= MINIMO_CARACTERES

  const { data: sugestoes = [] } = useQuery({
    queryKey: chaves.sugestoes(textoAtrasado),
    queryFn: () => api.mapa.sugestoes(textoAtrasado),
    enabled: habilitado,
    staleTime: 5 * 60_000,
    retry: false,
  })

  const visiveis = habilitado ? sugestoes.filter((s) => s.endereco !== valor) : []
  const expandido = visiveis.length > 0

  function escolher(sugestao: SugestaoEndereco) {
    aoMudar(sugestao.endereco)
    setAberto(false)
    setAtivo(-1)
  }

  function navegarComTeclado(evento: KeyboardEvent<HTMLInputElement>) {
    if (evento.key === 'ArrowDown') {
      evento.preventDefault()
      setAberto(true)
      setAtivo((atual) => Math.min(atual + 1, visiveis.length - 1))
    } else if (evento.key === 'ArrowUp') {
      evento.preventDefault()
      setAtivo((atual) => Math.max(atual - 1, -1))
    } else if (evento.key === 'Enter' && expandido && ativo >= 0) {
      evento.preventDefault()
      escolher(visiveis[ativo])
    } else if (evento.key === 'Escape') {
      setAberto(false)
    }
  }

  return (
    <div className="relative">
      <label htmlFor={id} className="mb-1.5 block text-sm font-semibold">
        {rotulo}
      </label>
      <div
        className={`flex min-h-12 items-center rounded-lg border bg-white focus-within:border-placa focus-within:ring-2 focus-within:ring-placa/20 ${erro ? 'border-prejuizo' : 'border-linha'}`}
      >
        <MapPin className="ml-3 size-5 shrink-0 text-asfalto-suave" aria-hidden="true" />
        <input
          id={id}
          type="text"
          role="combobox"
          autoComplete="off"
          aria-autocomplete="list"
          aria-expanded={expandido}
          aria-controls={idLista}
          aria-activedescendant={expandido && ativo >= 0 ? `${idLista}-${ativo}` : undefined}
          aria-invalid={erro ? true : undefined}
          value={valor}
          placeholder={placeholder}
          onChange={(evento) => {
            aoMudar(evento.target.value)
            setAberto(true)
            setAtivo(-1)
          }}
          onFocus={() => setAberto(true)}
          onBlur={() => setAberto(false)}
          onKeyDown={navegarComTeclado}
          className="h-12 w-full min-w-0 bg-transparent px-2.5 text-base outline-none placeholder:text-asfalto-suave/60"
        />
      </div>
      {erro && <p className="mt-1.5 text-sm text-prejuizo">{erro}</p>}

      <ul
        id={idLista}
        role="listbox"
        aria-label={`Sugestões para ${rotulo.toLowerCase()}`}
        hidden={!expandido}
        className="absolute inset-x-0 z-30 mt-1 overflow-hidden rounded-lg border border-linha bg-white shadow-[0_8px_24px_rgba(34,38,42,0.16)]"
      >
        {visiveis.map((sugestao, indice) => (
          <li
            key={`${sugestao.endereco}-${indice}`}
            id={`${idLista}-${indice}`}
            role="option"
            aria-selected={indice === ativo}
            // mousedown antes do blur do campo, para o clique não se perder
            onMouseDown={(evento) => evento.preventDefault()}
            onClick={() => escolher(sugestao)}
            className={`cursor-pointer border-b border-linha px-3 py-3 text-sm last:border-b-0 ${
              indice === ativo ? 'bg-placa-clara' : 'hover:bg-concreto'
            }`}
          >
            {sugestao.endereco}
          </li>
        ))}
      </ul>
    </div>
  )
}
