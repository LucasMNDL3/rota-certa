/** No DSEG7, "!" ocupa a largura de um dígito sem acender nenhum segmento. */
export function digitosLcd(valor: number, casas: number, inteiros = 1): { aceso: string; apagado: string } {
  const negativo = valor < 0
  const [parteInteira, parteDecimal] = Math.abs(valor).toFixed(casas).split('.')
  const comSinal = negativo ? `-${parteInteira}` : parteInteira
  const largura = Math.max(inteiros, comSinal.length)
  const inteiroAlinhado = comSinal.padStart(largura, '!')
  const aceso = casas > 0 ? `${inteiroAlinhado}.${parteDecimal}` : inteiroAlinhado
  const apagado = casas > 0 ? `${'8'.repeat(largura)}.${'8'.repeat(casas)}` : '8'.repeat(largura)
  return { aceso, apagado }
}
