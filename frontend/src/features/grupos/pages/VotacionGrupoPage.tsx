import { useEffect, useState } from 'react'
import { Link, useParams } from 'react-router'
import {
  ArrowLeft,
  Vote,
  Clock,
  Fuel,
  DollarSign,
  Gift,
  CheckCircle,
  CalendarClock,
  Users,
  Info,
  Trophy,
  Circle,
  Mail,
  Copy,
} from 'lucide-react'

import { LogoRueda } from '../../../components/marca/LogoRueda'
import { MenuPerfil } from '../../auth/components/MenuPerfil'

import { obtenerMiCuenta } from '../../../services/cuenta'
import { obtenerMisGrupos, regenerarInvitacion } from '../../../services/grupos'

import {
  obtenerVotacionGrupo,
  votarEnGrupo,
  desempatarVotacionGrupo,
} from '../../../services/votaciones'

import type {
  Grupo,
  InvitacionGrupo,
  IndiceGrupo,
  VotacionGrupo,
} from '../../../services/grupos'

import type { Participante } from '../../../types/api'

const catalogo = {
  nafta_ypf: {
    nombre: 'Nafta súper YPF',
    unidad: 'litro',
    unidadPlural: 'litros',
    Icono: Fuel,
    fondo: 'bg-confeti-mostaza/25',
    colorIcono: 'bg-confeti-mostaza',
  },
  dolar_mep: {
    nombre: 'Dólar MEP',
    unidad: 'dólar',
    unidadPlural: 'dólares',
    Icono: DollarSign,
    fondo: 'bg-confeti-turquesa/25',
    colorIcono: 'bg-confeti-turquesa',
  },
  cajita_feliz: {
    nombre: 'Cajita Feliz',
    unidad: 'cajita',
    unidadPlural: 'cajitas',
    Icono: Gift,
    fondo: 'bg-confeti-coral/15',
    colorIcono: 'bg-confeti-coral/50',
  },
}

function describirCantidad(
  indice: IndiceGrupo,
  cantidad: number,
): string {

  const datos = catalogo[indice]

  return `${cantidad.toLocaleString('es-AR')} ${
    cantidad === 1
      ? datos.unidad
      : datos.unidadPlural
  }`
}

function InvitacionesDelGrupo({ grupoId }: { grupoId: string }) {
  const [invitacion, setInvitacion] = useState<InvitacionGrupo | null>(null)
  const [confirmando, setConfirmando] = useState(false)
  const [generando, setGenerando] = useState(false)
  const [error, setError] = useState('')
  const [copiado, setCopiado] = useState(false)

  async function generar() {
    if (generando || !confirmando) return
    setGenerando(true)
    setError('')
    setCopiado(false)
    try {
      const nueva = await regenerarInvitacion(grupoId)
      setInvitacion(nueva)
      setConfirmando(false)
    } catch (err) {
      setError(err instanceof Error ? err.message : 'No pudimos generar la invitación.')
    } finally {
      setGenerando(false)
    }
  }

  async function copiar() {
    if (!invitacion) return
    setError('')
    try {
      await navigator.clipboard.writeText(invitacion.codigo)
      setCopiado(true)
    } catch {
      setError('No pudimos copiar el código. Podés seleccionarlo y copiarlo manualmente.')
    }
  }

  return (
    <section className="flex flex-col gap-4 rounded-card bg-confeti-lila/25 p-5">
      <div className="flex items-center gap-3">
        <span className="flex h-12 w-12 shrink-0 items-center justify-center rounded-control bg-confeti-lila">
          <Mail size={25} />
        </span>
        <h2 className="text-h3 font-extrabold">Invitaciones del grupo</h2>
      </div>
      <p>Generá un nuevo código para invitar a otras familias.</p>
      {invitacion && (
        <div className="flex flex-col gap-3 rounded-control bg-superficie p-4">
          <p role="status" className="font-bold">¡Nuevo código generado!</p>
          <p className="select-all break-all font-extrabold">{invitacion.codigo}</p>
          <p className="text-caption">Vencimiento: {new Date(invitacion.fechaExpiracion).toLocaleString('es-AR', { dateStyle: 'short', timeStyle: 'short' })}</p>
          <button type="button" onClick={copiar} disabled={generando} className="flex min-h-12 items-center justify-center gap-2 rounded-full bg-confeti-turquesa px-4 font-bold disabled:opacity-50">
            <Copy size={20} /> {copiado ? '¡Código copiado!' : 'Copiar código'}
          </button>
          <p className="text-caption">Guardá el código antes de salir. Por seguridad, no se podrá volver a consultar.</p>
        </div>
      )}
      {error && <p role="alert" className="rounded-control bg-error-bg p-3 text-error">{error}</p>}
      {confirmando ? (
        <div className="flex flex-col gap-3 rounded-control bg-superficie p-4">
          <p className="font-bold">El código anterior dejará de funcionar. Las familias que ya ingresaron seguirán perteneciendo al grupo.</p>
          <button type="button" onClick={generar} disabled={generando} className="min-h-12 rounded-full bg-confeti-turquesa px-4 font-extrabold disabled:opacity-50">{generando ? 'Generando...' : 'Confirmar nuevo código'}</button>
          <button type="button" disabled={generando} onClick={() => setConfirmando(false)} className="min-h-12 font-bold underline disabled:opacity-50">Cancelar</button>
        </div>
      ) : (
        <button type="button" onClick={() => { setError(''); setConfirmando(true) }} className="min-h-12 rounded-full bg-confeti-lila px-4 font-extrabold">Generar nuevo código</button>
      )}
    </section>
  )
}

export function VotacionGrupoPage() {

  const { grupoId } = useParams<{ grupoId: string }>()

  const [cuenta, setCuenta] =
    useState<Participante | null>(null)

  const [grupo, setGrupo] =
    useState<Grupo | null>(null)

  const [votacion, setVotacion] =
    useState<VotacionGrupo | null>(null)

  const [seleccion, setSeleccion] =
    useState<IndiceGrupo | null>(null)

  const [cargando, setCargando] = useState(true)
  const [guardando, setGuardando] = useState(false)

  const [error, setError] = useState('')
  const [mensaje, setMensaje] = useState('')
  const [intento, setIntento] = useState(0)
  const [ahora, setAhora] = useState<number | null>(null)

  useEffect(() => {

    let vigente = true

    async function cargarDatos() {

      setCargando(true)
      setError('')

      try {

        if (!grupoId) {
          throw new Error('No encontramos el grupo.')
        }

        const [datosCuenta, grupos, datosVotacion] =
          await Promise.all([
            obtenerMiCuenta(),
            obtenerMisGrupos(),
            obtenerVotacionGrupo(grupoId),
          ])

        const grupoActual = grupos.find(
          (item) => item.id === grupoId,
        )

        if (!grupoActual) {
          throw new Error('No pertenecés a este grupo.')
        }

        if (vigente) {

          setCuenta(datosCuenta)
          setGrupo(grupoActual)
          setVotacion(datosVotacion)
          setSeleccion(datosVotacion.miVoto)
          setAhora(Date.now())

        }

      } catch (err) {

        if (vigente) {

          setError(
            err instanceof Error
              ? err.message
              : 'No pudimos cargar la votación.',
          )

        }

      } finally {

        if (vigente) {
          setCargando(false)
        }

      }
    }

    void cargarDatos()

    return () => {
      vigente = false
    }

  }, [grupoId, intento])

  const abierta = votacion?.estado === 'abierta'

  const cerrada = votacion?.estado === 'cerrada'

  const pendienteDesempate =
    votacion?.estado === 'pendiente_desempate'

  const diasRestantes = votacion && ahora !== null
    ? Math.max(
        0,
        Math.ceil(
          (
            new Date(votacion.fechaVencimiento).getTime() -
            ahora
          ) / 86400000,
        ),
      )
    : 0

  const porcentajeParticipacion =
    votacion && votacion.cantidadParticipantes > 0
      ? Math.min(
          100,
          Math.round(
            votacion.cantidadVotaron /
              votacion.cantidadParticipantes *
              100,
          ),
        )
      : 0

  const maximoVotos = Math.max(
    0,
    ...(votacion?.opciones.map(
      (opcion) => opcion.votos,
    ) ?? []),
  )

  function puedeSeleccionar(
    indice: IndiceGrupo,
  ): boolean {

    if (!votacion || guardando) return false

    if (abierta && votacion.puedeVotar) {
      return true
    }

    if (
      pendienteDesempate &&
      votacion.puedeDesempatar
    ) {

      return votacion.opciones.some(
        (opcion) =>
          opcion.indice === indice &&
          opcion.votos === maximoVotos,
      )

    }

    return false
  }

  async function confirmarVoto() {

    if (
      !grupoId ||
      !seleccion ||
      !votacion ||
      guardando ||
      !puedeSeleccionar(seleccion)
    ) return

    setError('')
    setMensaje('')
    setGuardando(true)

    try {

      const actualizado =
        pendienteDesempate && votacion.puedeDesempatar

          ? await desempatarVotacionGrupo(
              grupoId,
              seleccion,
            )

          : await votarEnGrupo(
              grupoId,
              seleccion,
            )

      setVotacion(actualizado)
      setSeleccion(actualizado.miVoto)

      setMensaje(
        pendienteDesempate
          ? '¡El desempate se resolvió correctamente!'
          : '¡Tu voto fue registrado correctamente!',
      )

    } catch (err) {

      setError(
        err instanceof Error
          ? err.message
          : 'No pudimos registrar tu elección.',
      )

    } finally {

      setGuardando(false)

    }
  }

  return (

    <main className="min-h-dvh bg-crema px-5 py-8">

      <div className="mx-auto flex w-full max-w-2xl flex-col gap-6">

        {/* Encabezado */}

        <header className="flex items-center justify-between gap-4">

          <LogoRueda />

          {cuenta && (

            <MenuPerfil
              nombre={cuenta.nombre}
              apellido={cuenta.apellido}
            />

          )}

        </header>

        <Link
          to="/mis-grupos"
          className="flex w-fit items-center gap-2 font-bold text-tinta hover:underline"
        >

          <ArrowLeft size={20} />

          Volver a mis grupos

        </Link>

        {grupoId && (
          <nav aria-label="Actividad del grupo" className="flex flex-wrap gap-x-6 gap-y-2">
            <Link
              to={`/grupos/${grupoId}/colectas`}
              className="font-bold text-tinta hover:underline"
            >
              Cumpleaños y colectas
            </Link>
            <Link
              to={`/grupos/${grupoId}/aportes`}
              className="font-bold text-tinta hover:underline"
            >
              Aportes y pagos
            </Link>
            <Link
              to={`/grupos/${grupoId}/administracion`}
              className="font-bold text-tinta hover:underline"
            >
              Familia y administración
            </Link>
          </nav>
        )}

        {/* Presentación */}

        <section className="relative isolate overflow-hidden rounded-panel bg-confeti-mostaza/55 p-6">

          <div
            aria-hidden="true"
            className="pointer-events-none absolute inset-0 -z-10"
          >

            <span className="absolute -right-10 -top-12 h-32 w-32 rounded-full bg-confeti-coral" />

            <span className="absolute -bottom-10 -right-8 h-28 w-28 rounded-full bg-confeti-turquesa" />

            <span className="absolute right-24 top-12 h-7 w-7 rounded-full bg-confeti-lila" />

          </div>

          <div className="flex flex-col gap-2 pr-20 sm:pr-32">

            <p className="text-caption font-bold uppercase tracking-widest">

              Decidamos entre todos

            </p>

            <h1 className="break-words text-h1 font-extrabold">

              {grupo?.nombre ?? 'Votación del grupo'}

            </h1>

            <p>Votación inicial del ciclo lectivo</p>

          </div>

        </section>

        {/* Cargando */}

        {cargando && (

          <p role="status" className="py-6 text-center text-texto-suave">

            Cargando votación...

          </p>

        )}

        {/* Errores */}

        {error && (

          <div className="flex flex-col gap-3 rounded-control bg-error-bg p-4">

            <p role="alert" className="text-error">
              {error}
            </p>

            <button
              type="button"
              onClick={() =>
                setIntento((valor) => valor + 1)
              }
              className="font-bold text-error underline"
            >

              Actualizar votación

            </button>

          </div>

        )}

        {/* Confirmación */}

        {mensaje && (

          <div
            role="status"
            className="flex items-center gap-3 rounded-control bg-confeti-turquesa/25 p-4 font-bold"
          >

            <CheckCircle size={24} className="shrink-0" />

            {mensaje}

          </div>

        )}

        {!cargando && votacion && (

          <>

            {/* Estado de la votación */}

            {abierta && (

              <section className="flex items-center gap-4 rounded-card bg-confeti-lila/25 p-5">

                <span className="flex h-14 w-14 shrink-0 items-center justify-center rounded-control bg-confeti-lila">

                  <Clock size={28} />

                </span>

                <div className="flex flex-col gap-1">

                  <h2 className="text-h3 font-extrabold">

                    {diasRestantes === 0
                      ? 'Plazo de votación cumplido'
                      : diasRestantes === 1
                        ? 'Queda 1 día para votar'
                        : `Quedan ${diasRestantes} días para votar`}

                  </h2>

                  <p className="text-caption">

                    Cierre:{' '}

                    {new Date(
                      votacion.fechaVencimiento,
                    ).toLocaleString('es-AR', {
                      dateStyle: 'short',
                      timeStyle: 'short',
                    })}

                  </p>

                </div>

              </section>

            )}

            {pendienteDesempate && (

              <section className="flex flex-col gap-3 rounded-card bg-confeti-mostaza/30 p-5">

                <h2 className="text-h3 font-extrabold">

                  Votación empatada

                </h2>

                <p>

                  {votacion.puedeDesempatar
                    ? 'Elegí una de las opciones empatadas para definir el resultado final.'
                    : 'Estamos esperando que se resuelva el empate para conocer el resultado definitivo.'}

                </p>

              </section>

            )}

            {/* Resultado definitivo */}

            {cerrada &&
              votacion.indiceElegido &&
              votacion.cantidadUnidades !== null && (

              <section className="flex flex-col gap-4 rounded-card bg-confeti-turquesa/25 p-6">

                <span className="flex h-14 w-14 items-center justify-center rounded-control bg-confeti-turquesa">

                  <Trophy size={30} />

                </span>

                <h2 className="text-h2 font-extrabold">

                  ¡Ya tenemos un resultado!

                </h2>

                <p className="text-caption font-bold">

                  Referencia elegida por el grupo

                </p>

                <div className="rounded-control bg-superficie p-5">

                  <p className="text-h3 font-extrabold">

                    {catalogo[votacion.indiceElegido].nombre}

                  </p>

                  <p className="mt-2 text-h1 font-extrabold">

                    {describirCantidad(
                      votacion.indiceElegido,
                      votacion.cantidadUnidades,
                    )}

                  </p>

                </div>

                <p>

                  Esta será la referencia de valor
                  para las colectas del ciclo lectivo.

                </p>

              </section>

            )}

            {/* Explicación de las reglas */}

            <section className="flex flex-col gap-3 rounded-card bg-confeti-lila/15 p-5">

              <div className="flex items-center gap-3">

                <Info size={24} />

                <h2 className="text-h3 font-extrabold">

                  ¿Cómo funciona la votación?

                </h2>

              </div>

              <p>

                Las opciones y cantidades fueron establecidas
                por quien creó el grupo y no pueden modificarse
                desde esta votación.

              </p>

              <p>

                Cada participante puede elegir una opción
                y modificar su voto hasta el cierre.

              </p>

            </section>

            {/* Opciones */}

            <section className="flex flex-col gap-4">

              <h2 className="text-h2 font-extrabold">

                {cerrada
                  ? 'Resultados de la votación'
                  : pendienteDesempate
                    ? 'Opciones de votación'
                    : '¿Qué referencia preferís para los aportes?'}

              </h2>

              {votacion.opciones.map((opcion) => {

                const datos = catalogo[opcion.indice]

                const Icono = datos.Icono

                const seleccionada =
                  seleccion === opcion.indice

                const esMiVoto =
                  votacion.miVoto === opcion.indice

                const ganadora =
                  cerrada &&
                  votacion.indiceElegido === opcion.indice

                const habilitada =
                  puedeSeleccionar(opcion.indice)

                return (

                  <button
                    key={opcion.indice}
                    type="button"
                    disabled={!habilitada}
                    aria-pressed={seleccionada}
                    onClick={() =>
                      setSeleccion(opcion.indice)
                    }
                    className={`flex w-full flex-col gap-3 rounded-card border-2 p-5 text-left transition-colors ${datos.fondo} ${
                      seleccionada || ganadora
                        ? 'border-confeti-turquesa'
                        : 'border-transparent'
                    } ${
                      habilitada
                        ? 'cursor-pointer hover:border-confeti-turquesa'
                        : 'cursor-default'
                    }`}
                  >

                    <div className="flex items-center gap-4">

                      <span
                        className={`flex h-14 w-14 shrink-0 items-center justify-center rounded-control ${datos.colorIcono}`}
                      >

                        <Icono size={28} />

                      </span>

                      <div className="min-w-0 flex-1">

                        <p className="font-extrabold">

                          {datos.nombre}

                        </p>

                        <p className="text-h2 font-extrabold">

                          {describirCantidad(
                            opcion.indice,
                            opcion.cantidadUnidades,
                          )}

                        </p>

                      </div>

                      {seleccionada || ganadora

                        ? <CheckCircle size={26} className="shrink-0" />

                        : <Circle size={26} className="shrink-0 text-texto-suave" />

                      }

                    </div>

                    {esMiVoto && (

                      <span className="w-fit rounded-full bg-superficie/80 px-3 py-1 text-caption font-bold">

                        Mi voto registrado

                      </span>

                    )}

                    {ganadora && (

                      <span className="w-fit rounded-full bg-confeti-turquesa px-3 py-1 text-caption font-bold">

                        Opción ganadora

                      </span>

                    )}

                    {(cerrada || pendienteDesempate) && (

                      <p className="text-caption font-bold">

                        {opcion.votos}{' '}

                        {opcion.votos === 1
                          ? 'voto'
                          : 'votos'}

                      </p>

                    )}

                  </button>

                )

              })}

            </section>

            {/* Confirmar voto */}

            {(
              (abierta && votacion.puedeVotar) ||
              (pendienteDesempate && votacion.puedeDesempatar)
            ) && (

              <button
                type="button"
                onClick={confirmarVoto}
                disabled={
                  guardando ||
                  !seleccion ||
                  !puedeSeleccionar(seleccion) ||
                  (
                    abierta &&
                    seleccion === votacion.miVoto
                  )
                }
                className="flex min-h-14 w-full items-center justify-center gap-2 rounded-full bg-confeti-turquesa px-5 font-extrabold text-tinta transition-colors hover:bg-confeti-turquesa/80 disabled:cursor-not-allowed disabled:opacity-50"
              >

                <Vote size={22} />

                {guardando

                  ? 'Guardando...'

                  : pendienteDesempate

                    ? 'Confirmar desempate'

                    : votacion.miVoto

                      ? 'Actualizar mi voto'

                      : 'Confirmar mi voto'}

              </button>

            )}

            {/* Participación */}

            <section className="flex flex-col gap-4 rounded-card border border-borde bg-superficie p-5">

              <div className="flex items-center gap-3">

                <span className="flex h-12 w-12 items-center justify-center rounded-control bg-confeti-turquesa/30">

                  <Users size={25} />

                </span>

                <h2 className="text-h3 font-extrabold">

                  Participación del grupo

                </h2>

              </div>

              <div className="flex items-center justify-between gap-3">

                <p className="font-bold">

                  {votacion.cantidadVotaron} de{' '}

                  {votacion.cantidadParticipantes} participantes

                </p>

                <span className="rounded-full bg-confeti-turquesa/25 px-3 py-1 text-caption font-extrabold">

                  {porcentajeParticipacion}%

                </span>

              </div>

              <div
                role="progressbar"
                aria-label="Participación del grupo"
                aria-valuenow={porcentajeParticipacion}
                aria-valuemin={0}
                aria-valuemax={100}
                className="h-3 overflow-hidden rounded-full bg-borde"
              >

                <div
                  className="h-full rounded-full bg-confeti-turquesa transition-all"
                  style={{
                    width: `${porcentajeParticipacion}%`,
                  }}
                />

              </div>

              {abierta && (

                <p className="text-caption text-texto-suave">

                  Podés cambiar tu voto hasta el cierre
                  de la votación.

                </p>

              )}

              <button
                type="button"
                disabled={guardando}
                onClick={() =>
                  setIntento((valor) => valor + 1)
                }
                className="w-fit font-bold underline underline-offset-4"
              >

                Actualizar participación

              </button>

            </section>

            {grupoId && grupo && cuenta && grupo.id === grupoId && grupo.creadoPor === cuenta.id && (
              <InvitacionesDelGrupo key={grupoId} grupoId={grupoId} />
            )}

            {/* Inflación y actualización de aportes */}

            <section className="flex flex-col gap-4 rounded-card bg-confeti-mostaza/25 p-5">

              <div className="flex items-center gap-3">

                <span className="flex h-12 w-12 shrink-0 items-center justify-center rounded-control bg-confeti-mostaza">

                  <CalendarClock size={26} />

                </span>

                <h2 className="text-h3 font-extrabold">

                  ¿Cómo se actualizan los aportes?

                </h2>

              </div>

              <p>

                Para acompañar la inflación y mantener
                el valor de los regalos durante todo
                el ciclo lectivo, se utilizará el índice
                elegido por el grupo como referencia.

              </p>

              <div className="rounded-control bg-superficie/80 p-4">

                <p className="font-bold">

                  El importe en pesos de cada aporte se
                  calculará e informará el día anterior
                  al cumpleaños, según el valor vigente
                  del índice elegido.

                </p>

              </div>

              <p>

                Una vez informado, el importe quedará
                fijo para esa colecta.

              </p>

              <p className="text-caption text-texto-suave">

                Se vota una referencia de valor,
                no un monto fijo en pesos.

              </p>

            </section>

          </>

        )}

        {/* Pie de pantalla */}

        <footer className="flex flex-col items-center gap-3 border-t border-borde pt-6">

          <div
            className="flex items-center gap-2"
            aria-hidden="true"
          >

            <span className="h-3 w-3 rounded-full bg-confeti-mostaza" />

            <span className="h-3 w-3 rounded-full bg-confeti-turquesa" />

            <span className="h-3 w-3 rounded-full bg-confeti-coral" />

            <span className="h-3 w-3 rounded-full bg-confeti-lila" />

            <span className="h-3 w-3 rounded-full bg-confeti-cielo" />

          </div>

          <p className="text-center text-caption font-semibold text-texto-suave">

            Pequeños aportes, grandes alegrías.

          </p>

        </footer>

      </div>

    </main>

  )
}