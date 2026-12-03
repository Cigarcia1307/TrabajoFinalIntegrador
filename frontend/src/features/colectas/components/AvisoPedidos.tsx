import { useEffect, useState } from 'react'
import { Link } from 'react-router'
import { ArrowRight, BellRing } from 'lucide-react'
import { listarParticipantes, obtenerUsuarioActual } from '../../../services'
import { pedidosPendientes } from '../../participantes/lib/pedidosFecha'

/**
 * Aviso en Inicio para el organizador: cuántos pedidos de cambio de fecha esperan su decisión.
 * Sin pedidos (o para una familia), no muestra nada.
 */
export function AvisoPedidos() {
  const [cantidad, setCantidad] = useState(0)

  useEffect(() => {
    let vigente = true
    obtenerUsuarioActual()
      .then(async (usuario) => {
        if (usuario.rol !== 'ADMINISTRADOR') return
        const participantes = await listarParticipantes()
        if (vigente) setCantidad(pedidosPendientes(participantes).length)
      })
      .catch(() => undefined)
    return () => {
      vigente = false
    }
  }, [])

  if (cantidad === 0) return null

  return (
    <section
      role="status"
      className="flex flex-col gap-4 rounded-card bg-tinta p-5 text-white shadow-elevado sm:flex-row sm:items-center sm:justify-between md:p-6"
    >
      <div className="flex items-center gap-4">
        <span className="flex size-12 shrink-0 items-center justify-center rounded-full bg-confeti-mostaza text-tinta">
          <BellRing size={24} aria-hidden />
        </span>
        <div>
          <p className="text-lead font-extrabold">
            {cantidad === 1 ? 'Tenés 1 pedido para revisar' : `Tenés ${cantidad} pedidos para revisar`}
          </p>
          <p className="text-body text-white/80">
            {cantidad === 1 ? 'Una familia pidió' : 'Hay familias que pidieron'} cambiar la fecha de cumple de su hijo.
          </p>
        </div>
      </div>
      <Link
        to="/grupo"
        className="flex min-h-11 w-fit shrink-0 items-center gap-1.5 rounded-full bg-confeti-mostaza px-5 font-bold text-tinta hover:brightness-95"
      >
        Revisar ahora
        <ArrowRight size={16} aria-hidden />
      </Link>
    </section>
  )
}
