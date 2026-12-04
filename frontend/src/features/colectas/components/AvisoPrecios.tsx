import { useEffect, useState } from 'react'
import { Link } from 'react-router'
import { ArrowRight, TriangleAlert } from 'lucide-react'
import { obtenerUsuarioActual } from '../../../services'
import { obtenerCotizacionActual, obtenerIndiceVigente } from '../../../services/indices'
import { formatearFechaCorta } from '../../../lib/formato'
import { estadoPrecio, necesitaCarga } from '../../indices/lib/estadoPrecio'

const NOMBRE: Record<string, string> = {
  nafta_ypf: 'la nafta súper YPF',
  dolar_mep: 'el dólar MEP',
  cajita_feliz: 'la Cajita Feliz',
}

/**
 * En Inicio, para el organizador: avisa si el precio del índice del año está viejo.
 * Sin ese precio, el monto de los próximos cumples no se puede fijar.
 * Solo mira el índice que eligió el grupo: los otros no se usan para los montos.
 */
export function AvisoPrecios() {
  const [aviso, setAviso] = useState<string | null>(null)

  useEffect(() => {
    let vigente = true
    async function revisar() {
      const usuario = await obtenerUsuarioActual()
      if (usuario.rol !== 'ADMINISTRADOR') return
      const elegido = await obtenerIndiceVigente()
      if (!elegido) return
      const cotizacion = await obtenerCotizacionActual(elegido.indice).catch(() => undefined)
      const estado = estadoPrecio(elegido.indice, cotizacion)
      if (!vigente || !necesitaCarga(estado)) return
      const nombre = NOMBRE[elegido.indice] ?? 'el índice del año'
      setAviso(
        cotizacion
          ? `El precio de ${nombre} no se actualiza desde el ${formatearFechaCorta(cotizacion.fecha)}.`
          : `Todavía no hay precio de ${nombre}.`,
      )
    }
    revisar().catch(() => undefined)
    return () => {
      vigente = false
    }
  }, [])

  if (!aviso) return null

  return (
    <section
      role="status"
      className="flex flex-col gap-4 rounded-card border border-error/30 bg-error-bg p-5 shadow-sutil sm:flex-row sm:items-center sm:justify-between md:p-6"
    >
      <div className="flex items-start gap-4 text-error">
        <TriangleAlert size={24} className="mt-0.5 shrink-0" aria-hidden />
        <div>
          <p className="text-lead font-extrabold">{aviso}</p>
          <p className="text-body">
            Cargalo a mano antes del próximo cumple: el monto se fija con el precio del día hábil anterior.
          </p>
        </div>
      </div>
      <Link
        to="/indice"
        className="flex min-h-11 w-fit shrink-0 items-center gap-1.5 rounded-full bg-tinta px-5 font-bold text-white hover:bg-tinta-hover"
      >
        Cargar precio
        <ArrowRight size={16} aria-hidden />
      </Link>
    </section>
  )
}
