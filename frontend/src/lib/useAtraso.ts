import { useEffect, useState } from 'react'

/** Devolve o valor só depois que ele para de mudar por `ms` milissegundos (debounce). */
export function useAtraso<T>(valor: T, ms: number): T {
  const [atrasado, setAtrasado] = useState(valor)

  useEffect(() => {
    const temporizador = setTimeout(() => setAtrasado(valor), ms)
    return () => clearTimeout(temporizador)
  }, [valor, ms])

  return atrasado
}
