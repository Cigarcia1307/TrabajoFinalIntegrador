import type { HTMLAttributes } from 'react'
import { colorCumpleanero } from '../../lib/confeti'

interface CardProps extends HTMLAttributes<HTMLElement> {
  /** Si la card corresponde a un cumpleañero, su lugar en la rueda: se marca arriba con su color confeti. */
  ordenEnLaRueda?: number
  /** Se mantiene por compatibilidad: todas las cards llevan sombra sutil para separarse del fondo crema. */
  elevada?: boolean
}

// `elevada` se separa para que no llegue al <article> como atributo HTML.
// eslint-disable-next-line @typescript-eslint/no-unused-vars
export function Card({ ordenEnLaRueda, elevada, className = '', ...props }: CardProps) {
  const acento = ordenEnLaRueda ? `border-t-8 ${colorCumpleanero(ordenEnLaRueda).borde}` : ''
  return (
    <article
      className={`rounded-card bg-superficie p-4 md:p-6 ${acento} shadow-sutil ${className}`}
      {...props}
    />
  )
}
