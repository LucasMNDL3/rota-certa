/**
 * Marca do RotaCerta: o quadrado laranja com o ponto de saída e o "certo" da rota conferida,
 * seguido do nome em Archivo larga. No fundo grafite o nome fica branco.
 */
export function Logo({ tamanho = 'normal', tema = 'claro' }: { tamanho?: 'normal' | 'grande'; tema?: 'claro' | 'escuro' }) {
  const grande = tamanho === 'grande'
  return (
    <span className="inline-flex items-center gap-2.5" aria-label="RotaCerta" role="img">
      <svg viewBox="0 0 24 24" className={grande ? 'size-10' : 'size-8'} aria-hidden="true">
        <rect width="24" height="24" rx="6" fill="var(--color-marca)" />
        <circle cx="6.9" cy="12.6" r="2.15" fill="none" stroke="var(--color-grafite-profundo)" strokeWidth="2" />
        <path
          d="M9.7 13.7 12.5 16.5 18.2 8.4"
          fill="none"
          stroke="var(--color-grafite-profundo)"
          strokeWidth="2.6"
          strokeLinecap="round"
          strokeLinejoin="round"
        />
      </svg>
      <span
        className={`font-extrabold leading-none tracking-[-0.015em] [font-stretch:118%] ${grande ? 'text-[1.85rem]' : 'text-xl'} ${
          tema === 'escuro' ? 'text-white' : 'text-grafite'
        }`}
        aria-hidden="true"
      >
        RotaCerta
      </span>
    </span>
  )
}
