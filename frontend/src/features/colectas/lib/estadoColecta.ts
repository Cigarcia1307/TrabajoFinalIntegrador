import type { Colecta } from '../../../types/api'

/**
 * Estado de la colecta en palabras: cerrada, cobrándose (con el monto ya fijado) o próxima
 * (todavía sin monto: falta para el cumple).
 */
export function etiquetaEstado(colecta: Colecta): string {
  if (colecta.estadoColecta === 'cerrada') return 'Cerrada'
  return colecta.montoIndividualPesos > 0 ? 'Cobrándose' : 'Próxima'
}
