import type { ReactNode } from 'react'

/**
 * Fondo de las pantallas de acceso (login y registro): crema con círculos
 * de confeti suaves en los bordes y, abajo, la firma de la marca.
 */
export function FondoConfeti({ children }: { children: ReactNode }) {
  return (
    <main className="relative isolate flex min-h-dvh flex-col items-center justify-center overflow-hidden bg-fondo px-5 py-10">
      <div aria-hidden="true" className="pointer-events-none absolute inset-0 -z-10 overflow-hidden">
        <div className="absolute -left-24 -top-24 h-72 w-72 rounded-full bg-confeti-mostaza/45" />
        <div className="absolute -right-20 top-10 h-56 w-56 rounded-full bg-confeti-lila/40" />
        <div className="absolute -bottom-24 -right-20 h-80 w-80 rounded-full bg-confeti-turquesa/30" />
        <div className="absolute -left-16 bottom-12 h-48 w-48 rounded-full bg-confeti-coral/35" />
        <div className="absolute left-[18%] top-[30%] h-5 w-5 rounded-full bg-confeti-cielo" />
        <div className="absolute right-[16%] top-[38%] h-4 w-4 rounded-full bg-confeti-mostaza" />
      </div>

      <div className="flex w-full max-w-md flex-col items-center gap-6">
        {children}

        <div className="flex items-center gap-2" aria-hidden="true">
          <span className="h-3 w-3 rounded-full bg-confeti-mostaza" />
          <span className="h-3 w-3 rounded-full bg-confeti-turquesa" />
          <span className="h-3 w-3 rounded-full bg-confeti-coral" />
          <span className="h-3 w-3 rounded-full bg-confeti-lila" />
          <span className="h-3 w-3 rounded-full bg-confeti-cielo" />
        </div>
        <p className="text-center text-caption font-semibold text-texto-suave">
          Pequeños aportes, grandes alegrías.
        </p>
      </div>
    </main>
  )
}
