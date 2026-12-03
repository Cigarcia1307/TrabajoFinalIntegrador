import type { CSSProperties } from 'react'
import { UserRound } from 'lucide-react'

/**
 * Ícono de comunidad: tres personas apiladas, la del medio adelante y más grande,
 * como un grupo visto en perspectiva. ColectaApp es algo grupal, no individual.
 *
 * Colores confeti suavizados (mezclados con blanco) y un borde blanco que separa
 * cada círculo. Tamaños y colores van como estilos propios del componente para que
 * se vean igual en todos los navegadores.
 */
function suave(color: string, porcentaje: number) {
  return `color-mix(in srgb, var(--color-confeti-${color}) ${porcentaje}%, white)`
}

function Persona({ fondo, tam, icono, estilo }: { fondo: string; tam: number; icono: number; estilo?: CSSProperties }) {
  return (
    <span
      className="flex shrink-0 items-center justify-center rounded-full text-tinta"
      style={{ width: tam, height: tam, backgroundColor: fondo, boxShadow: '0 0 0 3px #fff', ...estilo }}
    >
      <UserRound size={icono} />
    </span>
  )
}

export function GrupoFamilias({ className = '' }: { className?: string }) {
  return (
    <span className={`flex items-end ${className}`} aria-hidden>
      <Persona
        fondo={suave('turquesa', 50)}
        tam={48}
        icono={20}
        estilo={{ marginRight: -20, paddingRight: 16, transform: 'translateY(4px)' }}
      />
      <Persona fondo={suave('lila', 60)} tam={64} icono={30} estilo={{ position: 'relative', zIndex: 1 }} />
      <Persona
        fondo={suave('coral', 50)}
        tam={48}
        icono={20}
        estilo={{ marginLeft: -20, paddingLeft: 16, transform: 'translateY(4px)' }}
      />
    </span>
  )
}
