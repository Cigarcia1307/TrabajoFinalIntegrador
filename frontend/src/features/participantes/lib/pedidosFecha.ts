import type { Beneficiario, Participante } from '../../../types/api'

/** Un pedido de cambio de fecha de cumple que espera la decisión del organizador. */
export interface PedidoFecha {
  participante: Participante
  hijo: Beneficiario
  /** Posición del hijo en la lista de la familia (la usa el backend para aprobar o rechazar). */
  indice: number
}

/** Todos los pedidos pendientes del grupo. */
export function pedidosPendientes(participantes: Participante[]): PedidoFecha[] {
  return participantes.flatMap((participante) =>
    (participante.hijos ?? []).flatMap((hijo, indice) =>
      hijo.fechaNacimientoSolicitada ? [{ participante, hijo, indice }] : [],
    ),
  )
}

/** 2017-05-10 → 10/05/2017 */
export function fechaLegible(iso: string): string {
  return iso.split('-').reverse().join('/')
}
