import type { Cotizacion, IndiceId } from '../../../types/api'

/**
 * Si el precio de un índice está al día o si la organización tiene que cargarlo a mano.
 *
 * - Dólar MEP y nafta se actualizan solos. Si el último precio es viejo, la fuente automática no
 *   está respondiendo y hay que cargarlo a mano. Si ya hay uno cargado a mano reciente, está cubierto.
 * - La Cajita Feliz no tiene fuente pública: siempre se carga a mano.
 */
export type EstadoPrecio = 'al-dia' | 'respaldo-manual' | 'falla-automatica' | 'manual' | 'manual-viejo' | 'sin-precio'

export const AUTOMATICOS: IndiceId[] = ['dolar_mep', 'nafta_ypf']

/** Días que puede tener el último precio antes de considerarlo viejo. */
const DIAS_TOLERANCIA: Record<IndiceId, number> = {
  dolar_mep: 4, // cubre fines de semana y feriados
  nafta_ypf: 15, // las estaciones informan sus precios cada tanto
  cajita_feliz: 30,
}

function diasDesde(fechaIso: string, hoy: Date): number {
  const [a, m, d] = fechaIso.split('-').map(Number)
  const fecha = new Date(a, m - 1, d)
  const inicioHoy = new Date(hoy.getFullYear(), hoy.getMonth(), hoy.getDate())
  return Math.round((inicioHoy.getTime() - fecha.getTime()) / 86_400_000)
}

export function estadoPrecio(indice: IndiceId, c: Cotizacion | undefined, hoy = new Date()): EstadoPrecio {
  if (!c) return 'sin-precio'
  const viejo = diasDesde(c.fecha, hoy) > DIAS_TOLERANCIA[indice]
  if (AUTOMATICOS.includes(indice)) {
    if (viejo) return 'falla-automatica'
    // La fuente automática no responde, pero la organización ya cargó un precio reciente: está cubierto.
    return c.fuente === 'cargada' ? 'respaldo-manual' : 'al-dia'
  }
  return viejo ? 'manual-viejo' : 'manual'
}

/** Estados en los que conviene que la organización cargue un precio. */
export function necesitaCarga(estado: EstadoPrecio): boolean {
  return estado === 'falla-automatica' || estado === 'sin-precio' || estado === 'manual-viejo'
}
