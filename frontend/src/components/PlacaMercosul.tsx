/** Placa no padrão Mercosul: faixa azul no topo, letras pretas em fundo branco. */
export function PlacaMercosul({ placa }: { placa: string }) {
  return (
    <span
      className="shrink-0 overflow-hidden rounded-[4px] border border-grafite/70 bg-white text-center"
      aria-label={`Placa ${placa}`}
    >
      <span className="block h-1.5 bg-[#1b3e8f]" aria-hidden="true" />
      <span className="block px-1.5 pb-0.5 pt-1 text-sm font-extrabold leading-none tracking-wider" aria-hidden="true">
        {placa}
      </span>
    </span>
  )
}
