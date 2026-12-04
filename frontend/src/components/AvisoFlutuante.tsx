import { CircleAlert, CircleCheck, X } from 'lucide-react'
import { useEffect } from 'react'
import type { MensagemFlutuante } from '../lib/useAvisoFlutuante'

/**
 * Resposta das trocas feitas direto na tabela: "VAN-01 agora está com Maria" ou o motivo da recusa.
 * Sucesso some sozinho; erro fica até ser fechado, porque traz o motivo do choque.
 */
export function AvisoFlutuante({ mensagem, aoFechar }: { mensagem: MensagemFlutuante | null; aoFechar: () => void }) {
  useEffect(() => {
    if (mensagem?.tom !== 'sucesso') return
    const temporizador = window.setTimeout(aoFechar, 5000)
    return () => window.clearTimeout(temporizador)
  }, [mensagem, aoFechar])

  if (!mensagem) return null
  const erro = mensagem.tom === 'erro'
  const Icone = erro ? CircleAlert : CircleCheck
  return (
    <div
      role={erro ? 'alert' : 'status'}
      className={`fixed inset-x-3 bottom-20 z-40 mx-auto flex max-w-xl items-start gap-2.5 rounded-lg border bg-white px-4 py-3 text-sm shadow-[0_8px_28px_rgb(16_17_20/0.18)] md:bottom-6 md:left-auto md:right-6 md:mx-0 ${
        erro ? 'border-perigo/40' : 'border-sucesso/30'
      }`}
    >
      <Icone className={`mt-px size-5 shrink-0 ${erro ? 'text-perigo' : 'text-sucesso'}`} aria-hidden="true" />
      <p className="min-w-0 flex-1">{mensagem.texto}</p>
      <button
        type="button"
        onClick={aoFechar}
        aria-label="Fechar aviso"
        className="-mr-1 flex size-6 shrink-0 items-center justify-center rounded-md text-grafite-suave hover:bg-fundo"
      >
        <X className="size-4" aria-hidden="true" />
      </button>
    </div>
  )
}
