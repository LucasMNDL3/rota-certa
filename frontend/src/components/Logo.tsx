/** Marca do RotaCerta no formato de placa de rodovia: fundo verde com filete branco. */
export function Logo({ tamanho = 'normal' }: { tamanho?: 'normal' | 'grande' }) {
  const grande = tamanho === 'grande'
  return (
    <span
      className={`inline-flex rounded-lg bg-placa ${grande ? 'p-1.5' : 'p-1'}`}
      aria-label="RotaCerta"
      role="img"
    >
      <span
        className={`rounded-[5px] border-2 border-white font-extrabold leading-none tracking-tight text-white ${
          grande ? 'px-4 pb-2 pt-2.5 text-3xl' : 'px-2.5 pb-1 pt-1.5 text-lg'
        }`}
        aria-hidden="true"
      >
        RotaCerta
      </span>
    </span>
  )
}
