import { useEffect, useState } from 'react'
import { Link } from 'react-router'
import { ArrowRight, Check, Clock } from 'lucide-react'
import {
  listarCiclos,
  listarColectas,
  listarParticipantes,
  obtenerIndiceVigente,
  obtenerParticipante,
  obtenerUsuarioActual,
  obtenerVotacionAbierta,
} from '../../../services'
import { calcularPasos, type EstadoPaso, type Paso, type SituacionGrupo } from '../lib/primerosPasos'

/**
 * Checklist de primeros pasos en Inicio.
 * Guía a quien recién llega según su rol y se va tildando sola con lo que ya hizo.
 * Cuando todos los pasos están hechos, desaparece.
 */

async function cargarSituacion(): Promise<SituacionGrupo> {
  const usuario = await obtenerUsuarioActual()
  const [participante, participantes, votacion, vigente, ciclos] = await Promise.all([
    obtenerParticipante(usuario.id),
    listarParticipantes(),
    obtenerVotacionAbierta(),
    obtenerIndiceVigente(),
    listarCiclos(),
  ])
  const cicloActivo = ciclos.find((c) => c.activo)
  const colectas = cicloActivo ? await listarColectas(cicloActivo.anio) : []

  return {
    esAdministrador: usuario.rol === 'ADMINISTRADOR',
    tieneHijos: (participante.hijos?.length ?? 0) > 0,
    cantidadParticipantes: participantes.length,
    votacionAbierta: votacion !== null,
    yaVoto: votacion?.miVoto != null,
    indiceElegido: vigente !== null,
    ruedaGenerada: colectas.length > 0,
  }
}

export function PrimerosPasos() {
  const [situacion, setSituacion] = useState<SituacionGrupo | null>(null)

  useEffect(() => {
    let vigente = true
    cargarSituacion()
      .then((s) => vigente && setSituacion(s))
      // Si algo falla, la guía no se muestra: el resto de Inicio sigue funcionando.
      .catch((error: unknown) => console.warn('[PrimerosPasos] No se pudo cargar la guía:', error))
    return () => {
      vigente = false
    }
  }, [])

  if (!situacion) return null
  return <ListaPrimerosPasos pasos={calcularPasos(situacion)} paraOrganizacion={situacion.esAdministrador} />
}

/** Vista de la checklist (separada para poder mostrarla con cualquier situación). */
export function ListaPrimerosPasos({ pasos, paraOrganizacion = false }: { pasos: Paso[]; paraOrganizacion?: boolean }) {
  const hechos = pasos.filter((p) => p.estado === 'hecho').length
  if (hechos === pasos.length) return null

  return (
    <section
      aria-labelledby="titulo-primeros-pasos"
      className="rounded-card bg-superficie p-5 shadow-sutil md:p-7"
    >
      <div className="flex flex-wrap items-baseline justify-between gap-2">
        <div>
          <p className="text-caption font-bold tracking-wider text-texto-suave">PRIMEROS PASOS</p>
          <h2 id="titulo-primeros-pasos" className="text-h2 font-extrabold text-tinta">
            Para empezar
          </h2>
        </div>
        <p className="text-caption font-bold text-tinta tabular-nums">
          {hechos} de {pasos.length} listos
        </p>
      </div>

      <p className="mt-2 max-w-2xl text-body text-tinta">
        {paraOrganizacion
          ? 'Te falta poco para que el grupo arranque: estos pasos dejan lista la rueda del año.'
          : 'Te falta poco para estar en la rueda.'}{' '}
        <Link to="/como-funciona" className="font-bold underline underline-offset-4">
          ¿Cómo funciona?
        </Link>
      </p>

      <div
        className="mt-4 h-2 overflow-hidden rounded-full bg-no-participa-bg"
        role="progressbar"
        aria-label="Pasos completados"
        aria-valuenow={hechos}
        aria-valuemin={0}
        aria-valuemax={pasos.length}
      >
        <div
          className="h-full rounded-full bg-pagado transition-[width]"
          style={{ width: `${(hechos / pasos.length) * 100}%` }}
        />
      </div>

      <ol className="mt-5 flex flex-col divide-y divide-borde">
        {pasos.map((paso, i) => (
          <li key={paso.titulo} className="flex items-start gap-4 py-4 first:pt-0 last:pb-0">
            <Marca estado={paso.estado} numero={i + 1} />

            <div className="flex min-w-0 flex-1 flex-col gap-3 sm:flex-row sm:items-start sm:justify-between">
              <div className="min-w-0">
                <p
                  className={`font-bold ${paso.estado === 'hecho' ? 'text-texto-suave' : 'text-tinta'}`}
                >
                  {paso.titulo}
                  {paso.estado === 'hecho' && <span className="sr-only"> (listo)</span>}
                </p>
                <p className="text-caption text-texto-suave">{paso.descripcion}</p>
              </div>

              {paso.estado === 'pendiente' && paso.ruta && (
                <Link
                  to={paso.ruta}
                  className="flex min-h-11 w-fit shrink-0 items-center gap-1.5 rounded-full bg-tinta px-4 text-body font-bold whitespace-nowrap text-white transition-colors hover:bg-tinta-hover"
                >
                  {paso.accion}
                  <ArrowRight size={16} aria-hidden />
                </Link>
              )}
            </div>
          </li>
        ))}
      </ol>
    </section>
  )
}

function Marca({ estado, numero }: { estado: EstadoPaso; numero: number }) {
  if (estado === 'hecho') {
    return (
      <span className="flex size-8 shrink-0 items-center justify-center rounded-full bg-pagado text-white">
        <Check size={18} strokeWidth={3} aria-hidden />
      </span>
    )
  }
  if (estado === 'esperando') {
    return (
      <span
        className="flex size-8 shrink-0 items-center justify-center rounded-full bg-no-participa-bg text-texto-suave"
        title="Depende de otra persona"
      >
        <Clock size={16} aria-hidden />
      </span>
    )
  }
  return (
    <span className="flex size-8 shrink-0 items-center justify-center rounded-full bg-confeti-mostaza font-extrabold text-tinta">
      {numero}
    </span>
  )
}
