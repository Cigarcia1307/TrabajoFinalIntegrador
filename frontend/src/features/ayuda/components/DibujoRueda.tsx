/**
 * Dibujo de la rueda: los cumples del grado en círculo, ordenados por fecha.
 * Las flechas muestran que la familia de cada cumple recauda el siguiente.
 */

const CUMPLES = [
  { inicial: 'T', mes: 'Mar', color: 'var(--color-confeti-mostaza)' },
  { inicial: 'S', mes: 'Jun', color: 'var(--color-confeti-turquesa)' },
  { inicial: 'V', mes: 'Sep', color: 'var(--color-confeti-coral)' },
  { inicial: 'M', mes: 'Oct', color: 'var(--color-confeti-lila)' },
  { inicial: 'B', mes: 'Nov', color: 'var(--color-confeti-cielo)' },
  { inicial: 'C', mes: 'Dic', color: 'var(--color-confeti-mostaza)' },
]

const CENTRO = 160
const RADIO = 112
const RADIO_NODO = 26

function punto(angulo: number, radio = RADIO) {
  const rad = ((angulo - 90) * Math.PI) / 180
  return { x: CENTRO + radio * Math.cos(rad), y: CENTRO + radio * Math.sin(rad) }
}

export function DibujoRueda({ className = '' }: { className?: string }) {
  const paso = 360 / CUMPLES.length
  // Margen en grados para que la flecha arranque y termine fuera de cada nodo.
  const margen = (RADIO_NODO / RADIO) * (180 / Math.PI) + 4

  return (
    <svg
      viewBox="18 18 284 284"
      role="img"
      aria-label="La rueda: seis cumples ordenados por fecha. Una flecha va de cada cumple al siguiente: la familia de cada cumple recauda el que sigue."
      className={className}
    >
      <defs>
        <marker id="punta-flecha" viewBox="0 0 10 10" refX="7" refY="5" markerWidth="7" markerHeight="7" orient="auto">
          <path d="M0 0 L10 5 L0 10 z" fill="var(--color-tinta)" />
        </marker>
      </defs>

      {CUMPLES.map((_, i) => {
        const desde = punto(i * paso + margen)
        const hasta = punto((i + 1) * paso - margen)
        return (
          <path
            key={`flecha-${i}`}
            d={`M ${desde.x} ${desde.y} A ${RADIO} ${RADIO} 0 0 1 ${hasta.x} ${hasta.y}`}
            fill="none"
            stroke="var(--color-tinta)"
            strokeWidth="2.5"
            strokeLinecap="round"
            markerEnd="url(#punta-flecha)"
          />
        )
      })}

      {CUMPLES.map((cumple, i) => {
        const { x, y } = punto(i * paso)
        return (
          <g key={cumple.inicial + cumple.mes}>
            <circle cx={x} cy={y} r={RADIO_NODO} fill={cumple.color} />
            <text x={x} y={y - 2} textAnchor="middle" fontSize="18" fontWeight="800" fill="var(--color-tinta)">
              {cumple.inicial}
            </text>
            <text x={x} y={y + 14} textAnchor="middle" fontSize="10" fontWeight="700" fill="var(--color-tinta)">
              {cumple.mes}
            </text>
          </g>
        )
      })}

      <text x={CENTRO} y={CENTRO - 6} textAnchor="middle" fontSize="17" fontWeight="800" fill="var(--color-tinta)">
        La rueda
      </text>
      <text x={CENTRO} y={CENTRO + 14} textAnchor="middle" fontSize="11" fill="var(--color-texto-suave)">
        cada familia recauda
      </text>
      <text x={CENTRO} y={CENTRO + 28} textAnchor="middle" fontSize="11" fill="var(--color-texto-suave)">
        el cumple siguiente
      </text>
    </svg>
  )
}
