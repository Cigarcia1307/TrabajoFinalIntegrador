
import type { Colecta, PrecioReferencia } from '../types/api'
import { api } from './http'

/**
 * GET /api/precios-referencia
 * Devuelve todos los precios de referencia ordenados por fecha.
 */
export async function listarPreciosReferencia(): Promise<PrecioReferencia[]> {
  return api.get<PrecioReferencia[]>('/api/precios-referencia')
}

/**
 * POST /api/precios-referencia/congelar/{colectaId}
 * Congela el monto individual de una colecta.
 */
export async function congelarMonto(colectaId: string): Promise<Colecta> {
  if (!colectaId.trim()) {
    throw new Error('El ID de la colecta es obligatorio')
  }

  return api.post<Colecta>(
    `/api/precios-referencia/congelar/${encodeURIComponent(colectaId)}`
  )
}

export async function congelarMontoDeGrupo(
  grupoId: string,
  cicloLectivoId: string,
  colectaId: string,
): Promise<Colecta> {
  if (!grupoId.trim() || !cicloLectivoId.trim() || !colectaId.trim()) {
    throw new Error('El grupo, el ciclo y la colecta son obligatorios')
  }
  return api.post<Colecta>(
    `/api/precios-referencia/grupos/${grupoId}/ciclos/${cicloLectivoId}/colectas/${colectaId}/congelar`,
  )
}

/**
 * Una colecta tiene el monto congelado cuando
 * ya tiene un valor positivo en pesos.
 */
export const estaCongelado = (montoIndividualPesos: number): boolean =>
  montoIndividualPesos > 0
