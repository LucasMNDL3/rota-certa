import { useCallback, useMemo, useState } from 'react'

export interface MensagemFlutuante {
  tom: 'sucesso' | 'erro'
  texto: string
}

/** Estado do aviso flutuante de uma tela (resposta das trocas feitas direto na tabela). */
export function useAvisoFlutuante() {
  const [mensagem, setMensagem] = useState<MensagemFlutuante | null>(null)
  const fechar = useCallback(() => setMensagem(null), [])
  return useMemo(
    () => ({
      mensagem,
      sucesso: (texto: string) => setMensagem({ tom: 'sucesso', texto }),
      erro: (texto: string) => setMensagem({ tom: 'erro', texto }),
      fechar,
    }),
    [mensagem, fechar],
  )
}
