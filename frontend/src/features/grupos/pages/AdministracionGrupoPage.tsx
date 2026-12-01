import { useEffect, useState } from 'react'
import { Link, useNavigate, useParams } from 'react-router'
import { ArrowLeft } from 'lucide-react'
import { LogoRueda } from '../../../components/marca/LogoRueda'
import { Boton, Card } from '../../../components/ui'
import { MenuPerfil } from '../../auth/components/MenuPerfil'
import { obtenerMiCuenta } from '../../../services/cuenta'
import {
  actualizarMisHijosDelGrupo,
  listarParticipantesGrupo,
  listarSolicitudesGrupo,
  obtenerMiMembresiaGrupo,
  obtenerMisGrupos,
  resolverSolicitudGrupo,
  solicitarBajaGrupo,
  transferirAdministracionGrupo,
} from '../../../services/grupos'
import type {
  Grupo,
  ParticipanteGrupo,
  SolicitudGrupo,
} from '../../../services/grupos'
import type { Participante } from '../../../types/api'

export function AdministracionGrupoPage() {
  const { grupoId } = useParams<{ grupoId: string }>()
  const navigate = useNavigate()
  const [cuenta, setCuenta] = useState<Participante | null>(null)
  const [grupo, setGrupo] = useState<Grupo | null>(null)
  const [miembros, setMiembros] = useState<ParticipanteGrupo[]>([])
  const [rol, setRol] = useState<'ADMINISTRADOR' | 'PARTICIPANTE'>('PARTICIPANTE')
  const [solicitudes, setSolicitudes] = useState<SolicitudGrupo[]>([])
  const [hijosSeleccionados, setHijosSeleccionados] = useState<string[]>([])
  const [nuevoAdministradorId, setNuevoAdministradorId] = useState('')
  const [cargando, setCargando] = useState(true)
  const [guardando, setGuardando] = useState(false)
  const [error, setError] = useState('')
  const [mensaje, setMensaje] = useState('')
  const [intento, setIntento] = useState(0)

  useEffect(() => {
    let vigente = true

    async function cargar() {
      if (!grupoId) {
        setError('No encontramos el grupo.')
        setCargando(false)
        return
      }
      setCargando(true)
      setError('')
      try {
        const [datosCuenta, grupos, membresia, solicitudesGrupo, participantes] =
          await Promise.all([
            obtenerMiCuenta(),
            obtenerMisGrupos(),
            obtenerMiMembresiaGrupo(grupoId),
            listarSolicitudesGrupo(grupoId),
            listarParticipantesGrupo(grupoId),
          ])
        const grupoActual = grupos.find((item) => item.id === grupoId)
        if (!grupoActual) throw new Error('No pertenecés a este grupo.')
        if (!vigente) return
        setCuenta(datosCuenta)
        setGrupo(grupoActual)
        setMiembros(participantes)
        setSolicitudes(solicitudesGrupo)
        setHijosSeleccionados(membresia.hijosIds ?? [])
        setRol(membresia.rol)
      } catch (err) {
        if (vigente) {
          setError(err instanceof Error ? err.message : 'No pudimos cargar el grupo.')
        }
      } finally {
        if (vigente) setCargando(false)
      }
    }

    void cargar()
    return () => { vigente = false }
  }, [grupoId, intento])

  const esAdmin = rol === 'ADMINISTRADOR'

  function alternarHijo(hijoId: string) {
    setHijosSeleccionados((actuales) =>
      actuales.includes(hijoId)
        ? actuales.filter((id) => id !== hijoId)
        : [...actuales, hijoId],
    )
  }

  async function guardarHijos() {
    if (!grupoId || guardando || hijosSeleccionados.length === 0) return
    setGuardando(true)
    setError('')
    setMensaje('')
    try {
      const resultado = await actualizarMisHijosDelGrupo(grupoId, hijosSeleccionados)
      setMensaje(resultado.descripcion)
      setIntento((actual) => actual + 1)
    } catch (err) {
      setError(err instanceof Error ? err.message : 'No pudimos actualizar los hijos.')
    } finally {
      setGuardando(false)
    }
  }

  async function salirDelGrupo() {
    if (!grupoId || guardando) return
    if (!window.confirm('¿Querés solicitar salir de este grupo?')) return
    setGuardando(true)
    setError('')
    setMensaje('')
    try {
      const resultado = await solicitarBajaGrupo(grupoId)
      setMensaje(resultado.descripcion)
      if (resultado.estado === 'APLICADO') {
        navigate('/mis-grupos')
      } else {
        setIntento((actual) => actual + 1)
      }
    } catch (err) {
      setError(err instanceof Error ? err.message : 'No pudimos procesar la solicitud.')
    } finally {
      setGuardando(false)
    }
  }

  async function resolver(solicitudId: string, aprobar: boolean) {
    if (!grupoId || guardando) return
    setGuardando(true)
    setError('')
    setMensaje('')
    try {
      const resultado = await resolverSolicitudGrupo(grupoId, solicitudId, aprobar)
      setMensaje(aprobar ? 'Solicitud aprobada.' : 'Solicitud rechazada.')
      setSolicitudes((actuales) => actuales.filter((s) => s.solicitudId !== solicitudId))
      if (resultado.tipo === 'BAJA' && aprobar) {
        setMiembros(await listarParticipantesGrupo(grupoId))
      }
    } catch (err) {
      setError(err instanceof Error ? err.message : 'No pudimos resolver la solicitud.')
    } finally {
      setGuardando(false)
    }
  }

  async function transferirAdministracion() {
    if (!grupoId || !nuevoAdministradorId || guardando) return
    setGuardando(true)
    setError('')
    setMensaje('')
    try {
      await transferirAdministracionGrupo(grupoId, nuevoAdministradorId)
      setMensaje('La administración del grupo fue transferida.')
      setRol('PARTICIPANTE')
      setSolicitudes(await listarSolicitudesGrupo(grupoId))
    } catch (err) {
      setError(err instanceof Error ? err.message : 'No pudimos transferir la administración.')
    } finally {
      setGuardando(false)
    }
  }

  if (cargando) {
    return <main className="min-h-dvh bg-crema px-5 py-8"><Card><p role="status">Cargando administración...</p></Card></main>
  }

  if (error && !grupo) {
    return (
      <main className="min-h-dvh bg-crema px-5 py-8">
        <div className="mx-auto max-w-2xl">
          <Card>
            <p role="alert" className="text-error">{error}</p>
            <Boton variante="secundario" onClick={() => setIntento((actual) => actual + 1)}>Volver a intentar</Boton>
          </Card>
        </div>
      </main>
    )
  }

  return (
    <main className="min-h-dvh bg-crema px-5 py-8">
      <div className="mx-auto flex w-full max-w-2xl flex-col gap-6">
        <header className="flex items-center justify-between gap-4">
          <LogoRueda />
          {cuenta && <MenuPerfil nombre={cuenta.nombre} apellido={cuenta.apellido} />}
        </header>
        <Link to={`/grupos/${grupoId}`} className="flex w-fit items-center gap-2 font-bold text-tinta hover:underline">
          <ArrowLeft size={20} /> Volver al grupo
        </Link>
        <section className="rounded-panel bg-confeti-turquesa/30 p-6">
          <h1 className="text-h1 font-extrabold">Familia y administración</h1>
          <p className="mt-2">{grupo?.nombre}</p>
        </section>

        {error && <p role="alert" className="rounded-control bg-error-bg p-3 text-error">{error}</p>}
        {mensaje && <p role="status" className="rounded-control bg-confeti-turquesa/30 p-3">{mensaje}</p>}

        <Card>
          <div className="flex flex-col gap-4">
            <h2 className="text-h3 font-extrabold">Hijos asociados al grupo</h2>
            <p>Elegí cuáles de tus hijos participan en esta rueda.</p>
            {!cuenta?.hijos?.length && <p>No tenés hijos registrados en tu cuenta.</p>}
            {cuenta?.hijos?.map((hijo) => {
              const hijoId = hijo.id
              if (!hijoId) return null
              return (
                <label key={hijoId} className="flex min-h-12 items-center gap-3">
                  <input
                    type="checkbox"
                    checked={hijosSeleccionados.includes(hijoId)}
                    onChange={() => alternarHijo(hijoId)}
                    className="h-5 w-5 accent-confeti-turquesa"
                  />
                  <span>{hijo.nombre}</span>
                </label>
              )
            })}
            <Boton onClick={guardarHijos} disabled={guardando || hijosSeleccionados.length === 0}>
              {guardando ? 'Guardando...' : 'Guardar hijos asociados'}
            </Boton>
          </div>
        </Card>

        {!esAdmin && solicitudes.length > 0 && (
          <Card>
            <div className="flex flex-col gap-3">
              <h2 className="text-h3 font-extrabold">Mis solicitudes</h2>
              {solicitudes.map((solicitud) => (
                <p key={solicitud.solicitudId} className="rounded-control border border-borde p-3">
                  {solicitud.descripcion} Estado: {solicitud.estado.toLowerCase()}.
                </p>
              ))}
            </div>
          </Card>
        )}

        <Card>
          <div className="flex flex-col gap-3">
            <h2 className="text-h3 font-extrabold">Salir del grupo</h2>
            <p>Si tenés pagos pendientes, la solicitud quedará a revisión del administrador. Al aprobarla, los aportes ya generados seguirán disponibles para saldarlos.</p>
            <Boton variante="secundario" onClick={salirDelGrupo} disabled={guardando || esAdmin}>
              Solicitar salir del grupo
            </Boton>
            {esAdmin && <p className="text-caption">Transferí la administración antes de salir.</p>}
          </div>
        </Card>

        {esAdmin && (
          <>
            <Card>
              <div className="flex flex-col gap-4">
                <h2 className="text-h3 font-extrabold">Solicitudes pendientes</h2>
                {solicitudes.length === 0 && <p>No hay solicitudes pendientes.</p>}
                {solicitudes.map((solicitud) => (
                  <article key={solicitud.solicitudId} className="flex flex-col gap-3 rounded-control border border-borde p-4">
                    <p className="font-bold">{solicitud.descripcion}</p>
                    {solicitud.tipo === 'CAMBIO_HIJOS' && (
                      <p>Hijos solicitados: {solicitud.nombresHijos.join(', ') || '—'}</p>
                    )}
                    <div className="flex flex-wrap gap-3">
                      <Boton onClick={() => void resolver(solicitud.solicitudId, true)} disabled={guardando}>Aprobar</Boton>
                      <Boton variante="secundario" onClick={() => void resolver(solicitud.solicitudId, false)} disabled={guardando}>Rechazar</Boton>
                    </div>
                  </article>
                ))}
              </div>
            </Card>

            <Card>
              <div className="flex flex-col gap-4">
                <h2 className="text-h3 font-extrabold">Transferir administración</h2>
                <label className="flex flex-col gap-2">
                  <span>Nuevo administrador</span>
                  <select
                    value={nuevoAdministradorId}
                    onChange={(event) => setNuevoAdministradorId(event.target.value)}
                    className="min-h-12 rounded-control border border-borde bg-superficie px-3"
                  >
                    <option value="">Elegí una persona</option>
                    {miembros.filter((miembro) => miembro.id !== cuenta?.id).map((miembro) => (
                      <option key={miembro.id} value={miembro.id}>
                        {miembro.nombre} {miembro.apellido}
                      </option>
                    ))}
                  </select>
                </label>
                <Boton variante="secundario" onClick={transferirAdministracion} disabled={guardando || !nuevoAdministradorId}>
                  Transferir administración
                </Boton>
              </div>
            </Card>
          </>
        )}
      </div>
    </main>
  )
}
