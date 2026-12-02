import type { ReactNode } from 'react'

type Color = 'mostaza' | 'turquesa' | 'coral' | 'lila' | 'cielo'

interface EncabezadoPaginaProps {
  /** Frase corta en mayúsculas arriba del título (opcional). */
  etiqueta?: string
  titulo: string
  descripcion?: ReactNode
  /** Color de fondo del encabezado. Cada sección usa uno distinto. */
  color?: Color
  /** Contenido extra a la derecha o debajo (por ejemplo, un selector). */
  children?: ReactNode
}

// Clases completas (Tailwind solo genera las que aparecen escritas tal cual).
const fondos: Record<Color, string> = {
  mostaza: 'bg-confeti-mostaza/55',
  turquesa: 'bg-confeti-turquesa/40',
  coral: 'bg-confeti-coral/40',
  lila: 'bg-confeti-lila/45',
  cielo: 'bg-confeti-cielo/45',
}

// Los círculos decorativos usan los otros colores de la paleta.
const circulos: Record<Color, [string, string, string]> = {
  mostaza: ['bg-confeti-coral', 'bg-confeti-turquesa', 'bg-confeti-lila'],
  turquesa: ['bg-confeti-mostaza', 'bg-confeti-coral', 'bg-confeti-lila'],
  coral: ['bg-confeti-mostaza', 'bg-confeti-turquesa', 'bg-confeti-cielo'],
  lila: ['bg-confeti-mostaza', 'bg-confeti-turquesa', 'bg-confeti-coral'],
  cielo: ['bg-confeti-mostaza', 'bg-confeti-coral', 'bg-confeti-lila'],
}

/**
 * Encabezado de color de cada pantalla (sistema de diseño "Confeti").
 * El texto siempre va en tinta para mantener el contraste; el color lo dan
 * el fondo y los círculos decorativos.
 */
export function EncabezadoPagina({
  etiqueta,
  titulo,
  descripcion,
  color = 'mostaza',
  children,
}: EncabezadoPaginaProps) {
  const [grande, mediano, chico] = circulos[color]

  return (
    <section className={`relative isolate overflow-hidden rounded-panel p-6 ${fondos[color]}`}>
      <div aria-hidden="true" className="pointer-events-none absolute inset-0 -z-10">
        <span className={`absolute -right-10 -top-12 h-32 w-32 rounded-full ${grande}`} />
        <span className={`absolute -bottom-10 -right-8 h-28 w-28 rounded-full ${mediano}`} />
        <span className={`absolute right-24 top-12 h-7 w-7 rounded-full ${chico}`} />
      </div>

      <div className="flex flex-col gap-2 pr-20 sm:pr-32">
        {etiqueta && (
          <p className="text-caption font-bold uppercase tracking-widest text-tinta">{etiqueta}</p>
        )}
        <h1 className="text-h1 font-extrabold text-tinta">{titulo}</h1>
        {descripcion && <p className="text-body text-tinta">{descripcion}</p>}
      </div>

      {children && <div className="mt-4">{children}</div>}
    </section>
  )
}
