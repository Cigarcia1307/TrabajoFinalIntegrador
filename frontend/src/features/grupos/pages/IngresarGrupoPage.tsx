import { useEffect, useState } from 'react'
import type { FormEvent } from 'react'
import { Link, useLocation } from 'react-router'
import {
  ArrowLeft,
  Mail,
  Users,
  Cake,
  Vote,
  Fuel,
  DollarSign,
  Gift,
  Plus,
  Clock,
  CheckCircle,
  CalendarClock,
  Circle,
  Info,
} from 'lucide-react'

import { LogoRueda } from '../../../components/marca/LogoRueda'
import { MenuPerfil } from '../../auth/components/MenuPerfil'
import { obtenerMiCuenta } from '../../../services/cuenta'

import {
  consultarInvitacion,
  ingresarGrupo,
} from '../../../services/grupos'

import type {
  IndiceGrupo,
  ConsultaInvitacionResponse,
  IngresoGrupoResponse,
} from '../../../services/grupos'

import type { Participante } from '../../../types/api'

const catalogo = {
  nafta_ypf: {
    nombre: 'Nafta súper YPF',
    unidad: 'litro',
    plural: 'litros',
    Icono: Fuel,
    fondo: 'bg-confeti-mostaza/25',
    colorIcono: 'bg-confeti-mostaza',
  },
  dolar_mep: {
    nombre: 'Dólar MEP',
    unidad: 'dólar',
    plural: 'dólares',
    Icono: DollarSign,
    fondo: 'bg-confeti-turquesa/25',
    colorIcono: 'bg-confeti-turquesa',
  },
  cajita_feliz: {
    nombre: 'Cajita Feliz',
    unidad: 'cajita',
    plural: 'cajitas',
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
    cantidad === 1 ? datos.unidad : datos.plural
  }`
}

function formatearFecha(fecha: string): string {
  return fecha.split('-').reverse().join('/')
}

interface BorradorIngreso {
  cuentaId: string
  codigo: string
  hijosIds: string[]
  seleccion: IndiceGrupo | null
  votacionId: string
}

export function IngresarGrupoPage() {
  const location = useLocation()
  const [borrador] = useState<BorradorIngreso | undefined>(
    () => location.state?.borrador,
  )

  const [cuenta, setCuenta] =
    useState<Participante | null>(null)

  const [codigo, setCodigo] = useState('')

  const [invitacion, setInvitacion] =
    useState<ConsultaInvitacionResponse | null>(null)

  const [hijosIds, setHijosIds] =
    useState<string[]>([])

  const [seleccion, setSeleccion] =
    useState<IndiceGrupo | null>(null)

  const [aceptaCondiciones, setAceptaCondiciones] =
    useState(false)

  const [resultado, setResultado] =
    useState<IngresoGrupoResponse | null>(null)

  const [cargando, setCargando] = useState(true)
  const [consultando, setConsultando] = useState(false)
  const [guardando, setGuardando] = useState(false)

  const [error, setError] = useState('')
  const [intento, setIntento] = useState(0)

  useEffect(() => {

    let vigente = true

    async function cargarCuenta() {

      setCargando(true)
      setError('')

      try {

        const datos = await obtenerMiCuenta()

        if (vigente) {
          setCuenta(datos)
        }

        if (borrador && borrador.cuentaId === datos.id) {
          if (vigente) setCodigo(borrador.codigo)
          const respuesta = await consultarInvitacion(borrador.codigo)
          if (vigente) {
            setInvitacion(respuesta)
            setHijosIds(borrador.hijosIds.filter((id) =>
              datos.hijos?.some((hijo) => hijo.id === id),
            ))
            if (respuesta.votacion.estado === 'abierta' &&
                respuesta.votacion.votacionId === borrador.votacionId &&
                respuesta.votacion.opciones.some((opcion) => opcion.indice === borrador.seleccion)) {
              setSeleccion(borrador.seleccion)
            }
          }
        }

      } catch (err) {

        if (vigente) {
          setError(
            err instanceof Error
              ? err.message
              : 'No pudimos cargar tu cuenta.',
          )
        }

      } finally {

        if (vigente) {
          setCargando(false)
        }

      }
    }

    void cargarCuenta()

    return () => {
      vigente = false
    }

  }, [intento, borrador])

  const votacion = invitacion?.votacion

  const abierta = votacion?.estado === 'abierta'

  const cerrada = votacion?.estado === 'cerrada'

  const pendienteDesempate =
    votacion?.estado === 'pendiente_desempate'

  const hijos = cuenta?.hijos ?? []

  function seleccionarHijo(id: string) {

    setHijosIds((anteriores) =>
      anteriores.includes(id)
        ? anteriores.filter((hijoId) => hijoId !== id)
        : [...anteriores, id],
    )
  }

  function cambiarCodigo() {

    setInvitacion(null)
    setSeleccion(null)
    setAceptaCondiciones(false)
    setHijosIds([])
    setError('')

  }

  async function buscarGrupo(
    evento: FormEvent<HTMLFormElement>,
  ) {

    evento.preventDefault()

    if (consultando || !cuenta) return

    if (!codigo.trim()) {
      setError('Ingresá el código de invitación.')
      return
    }

    setError('')
    setConsultando(true)
    setInvitacion(null)
    setSeleccion(null)
    setAceptaCondiciones(false)

    try {

      const respuesta = await consultarInvitacion(
        codigo.trim(),
      )

      setInvitacion(respuesta)

    } catch (err) {

      setError(
        err instanceof Error
          ? err.message
          : 'No pudimos encontrar el grupo.',
      )

    } finally {

      setConsultando(false)

    }
  }

  async function confirmarIngreso() {

    if (
      !invitacion ||
      !votacion ||
      guardando ||
      resultado
    ) return

    setError('')

    if (hijosIds.length === 0) {

      setError(
        'Seleccioná al menos un hijo para participar.',
      )

      return
    }

    if (abierta && !seleccion) {

      setError(
        'Elegí una opción para registrar tu voto.',
      )

      return
    }

    if (
      cerrada &&
      (
        !aceptaCondiciones ||
        !votacion.indiceElegido ||
        votacion.cantidadUnidades === null
      )
    ) {

      setError(
        'Debés aceptar las condiciones vigentes del grupo.',
      )

      return
    }

    if (!abierta && !cerrada) {

      setError(
        'La votación todavía no permite nuevos ingresos.',
      )

      return
    }

    setGuardando(true)

    try {

      const respuesta = await ingresarGrupo({

        codigo: codigo.trim(),

        hijosIds,

        votacionId: votacion.votacionId,

        aceptaCondiciones,

        ...(abierta && seleccion
          ? { indiceVotado: seleccion }
          : {}),

        ...(cerrada &&
          votacion.indiceElegido &&
          votacion.cantidadUnidades !== null

          ? {
              indiceAceptado: votacion.indiceElegido,
              cantidadAceptada: votacion.cantidadUnidades,
            }

          : {}),

      })

      setResultado(respuesta)

      window.scrollTo({
        top: 0,
        behavior: 'smooth',
      })

    } catch (err) {

      setError(
        err instanceof Error
          ? err.message
          : 'No pudimos completar el ingreso al grupo.',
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

              Compartamos más alegrías

            </p>

            <h1 className="text-h1 font-extrabold">

              {resultado
                ? '¡Ya sos parte del grupo!'
                : 'Tengo una invitación'}

            </h1>

            <p>

              {resultado
                ? 'Ya podemos celebrar juntos.'
                : 'Sumate a tu grupo de cumpleaños.'}

            </p>

          </div>

        </section>

        {cargando && (

          <p
            role="status"
            className="py-6 text-center text-texto-suave"
          >

            Cargando información...

          </p>

        )}

        {error && (

          <div className="flex flex-col gap-3 rounded-control bg-error-bg p-4">

            <p role="alert" className="text-error">

              {error}

            </p>

            {!cuenta && !cargando && (

              <button
                type="button"
                onClick={() =>
                  setIntento((valor) => valor + 1)
                }
                className="font-bold text-error underline"
              >

                Volver a intentar

              </button>

            )}

          </div>

        )}

        {/* Ingresar código */}

        {!cargando &&
          cuenta &&
          !invitacion &&
          !resultado && (

          <form
            onSubmit={buscarGrupo}
            className="flex flex-col gap-5 rounded-card bg-confeti-lila/25 p-6"
          >

            <div className="flex items-center gap-3">

              <span className="flex h-12 w-12 items-center justify-center rounded-control bg-confeti-lila">

                <Mail size={26} />

              </span>

              <h2 className="text-h3 font-extrabold">

                Código de invitación

              </h2>

            </div>

            <p>

              Ingresá el código que te compartieron
              para sumarte al grupo.

            </p>

            <label className="flex flex-col gap-2 font-bold">

              Código recibido

              <input
                type="text"
                required
                autoComplete="off"
                autoCapitalize="none"
                spellCheck={false}
                value={codigo}
                onChange={(e) => {
                  setCodigo(e.target.value)
                  setError('')
                }}
                placeholder="Pegá tu código acá"
                className="w-full rounded-control border border-borde-control bg-superficie p-4 font-normal text-tinta"
              />

            </label>

            <button
              type="submit"
              disabled={consultando || !codigo.trim()}
              className="flex min-h-14 items-center justify-center gap-2 rounded-full bg-confeti-turquesa px-5 font-extrabold disabled:cursor-not-allowed disabled:opacity-50"
            >

              <Users size={22} />

              {consultando
                ? 'Buscando grupo...'
                : 'Buscar mi grupo'}

            </button>

          </form>

        )}

        {/* Grupo encontrado */}

        {invitacion && votacion && !resultado && (

          <>

            <section className="flex flex-col gap-4 rounded-card bg-confeti-turquesa/25 p-6">

              <div className="flex items-center gap-3">

                <CheckCircle size={28} />

                <h2 className="text-h3 font-extrabold">

                  ¡Encontramos tu grupo!

                </h2>

              </div>

              <div className="rounded-control bg-superficie p-4">

                <p className="text-h2 font-extrabold">

                  {invitacion.nombre}

                </p>

              </div>

              <button
                type="button"
                disabled={guardando}
                onClick={cambiarCodigo}
                className="w-fit font-bold underline underline-offset-4"
              >

                Usar otro código

              </button>

            </section>

            {/* Desempate pendiente */}

            {pendienteDesempate && (

              <section className="flex flex-col gap-3 rounded-card bg-confeti-mostaza/25 p-5">

                <div className="flex items-center gap-3">

                  <Clock size={26} />

                  <h2 className="text-h3 font-extrabold">

                    Votación pendiente de desempate

                  </h2>

                </div>

                <p>

                  El grupo todavía está definiendo
                  las condiciones de participación.

                  Volvé a consultar la invitación
                  cuando se haya resuelto el empate.

                </p>

                <button
                  type="button"
                  onClick={cambiarCodigo}
                  className="font-bold underline"
                >

                  Volver a consultar

                </button>

              </section>

            )}

            {!abierta &&
              !cerrada &&
              !pendienteDesempate && (

              <section className="rounded-card bg-confeti-mostaza/25 p-5">

                Por el momento no es posible ingresar
                a este grupo. Volvé a consultar
                la invitación más adelante.

              </section>

            )}

            {(abierta || cerrada) && (

              <>

                {/* Hijos participantes */}

                <section className="flex flex-col gap-4 rounded-card bg-confeti-turquesa/15 p-5">

                  <div className="flex items-center gap-3">

                    <span className="flex h-12 w-12 items-center justify-center rounded-control bg-confeti-turquesa">

                      <Cake size={26} />

                    </span>

                    <h2 className="text-h3 font-extrabold">

                      ¿Quiénes participan?

                    </h2>

                  </div>

                  <p>

                    Seleccioná los hijos que pertenecen
                    a esta sala o curso.

                  </p>

                  {hijos.length === 0 && (

                    <div className="rounded-control bg-superficie p-4">

                      Todavía no tenés hijos registrados.
                      Agregá al menos uno para ingresar.

                    </div>

                  )}

                  {hijos.map((hijo, indice) => (

                    <label
                      key={hijo.id ?? indice}
                      className={`flex cursor-pointer items-center gap-4 rounded-control border-2 bg-superficie p-4 ${
                        hijo.id && hijosIds.includes(hijo.id)
                          ? 'border-confeti-turquesa'
                          : 'border-transparent'
                      }`}
                    >

                      <input
                        type="checkbox"
                        disabled={!hijo.id || guardando}
                        checked={
                          !!hijo.id &&
                          hijosIds.includes(hijo.id)
                        }
                        onChange={() => {
                          if (hijo.id) {
                            seleccionarHijo(hijo.id)
                          }
                        }}
                        className="h-5 w-5 shrink-0 accent-confeti-turquesa"
                      />

                      <div className="flex flex-col gap-1">

                        <span className="font-extrabold">

                          {hijo.nombre}

                        </span>

                        <span className="text-caption text-texto-suave">

                          {formatearFecha(
                            hijo.fechaNacimiento,
                          )}

                        </span>

                        {!hijo.id && (

                          <span className="text-caption text-error">

                            Este hijo no tiene identificador válido.

                          </span>

                        )}

                      </div>

                    </label>

                  ))}

                  <Link
                    to="/mi-cuenta/hijos"
                    state={{
                      origen: '/ingresar-grupo',
                      borrador: {
                        cuentaId: cuenta?.id,
                        codigo: codigo.trim(),
                        hijosIds,
                        seleccion,
                        votacionId: votacion.votacionId,
                      },
                    }}
                    className="flex w-fit items-center gap-2 font-bold underline underline-offset-4"
                  >

                    <Plus size={20} />

                    Registrar otro hijo

                  </Link>

                </section>

                {/* Votación abierta */}

                {abierta && (

                  <>

                    <section className="flex flex-col gap-3 rounded-card bg-confeti-lila/25 p-5">

                      <div className="flex items-center gap-3">

                        <Clock size={26} />

                        <h2 className="text-h3 font-extrabold">

                          La votación está abierta

                        </h2>

                      </div>

                      <p>

                        Cierre:{' '}

                        {new Date(
                          votacion.fechaVencimiento,
                        ).toLocaleString('es-AR', {
                          dateStyle: 'short',
                          timeStyle: 'short',
                        })}

                      </p>

                      <p>

                        Para ingresar al grupo debés
                        elegir una opción. Podrás
                        modificar tu voto hasta el cierre.

                      </p>

                    </section>

                    <section className="flex flex-col gap-3 rounded-card bg-confeti-lila/15 p-5">

                      <div className="flex items-center gap-3">

                        <Info size={24} />

                        <h2 className="text-h3 font-extrabold">

                          ¿Cómo funciona la votación?

                        </h2>

                      </div>

                      <p>

                        Las opciones y cantidades fueron
                        establecidas por quien creó el grupo
                        y no pueden modificarse.

                      </p>

                    </section>

                    <section className="flex flex-col gap-4">

                      <h2 className="text-h2 font-extrabold">

                        ¿Qué referencia preferís
                        para los aportes?

                      </h2>

                      {votacion.opciones.map((opcion) => {

                        const datos =
                          catalogo[opcion.indice]

                        const Icono = datos.Icono

                        const seleccionada =
                          seleccion === opcion.indice

                        return (

                          <button
                            key={opcion.indice}
                            type="button"
                            disabled={guardando}
                            aria-pressed={seleccionada}
                            onClick={() =>
                              setSeleccion(opcion.indice)
                            }
                            className={`flex w-full items-center gap-4 rounded-card border-2 p-5 text-left transition-colors ${datos.fondo} ${
                              seleccionada
                                ? 'border-confeti-turquesa'
                                : 'border-transparent'
                            }`}
                          >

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

                            {seleccionada

                              ? <CheckCircle size={26} />

                              : <Circle size={26} className="text-texto-suave" />

                            }

                          </button>

                        )

                      })}

                    </section>

                  </>

                )}

                {/* Votación cerrada */}

                {cerrada &&
                  votacion.indiceElegido &&
                  votacion.cantidadUnidades !== null && (

                  <section className="flex flex-col gap-4 rounded-card bg-confeti-lila/25 p-5">

                    <div className="flex items-center gap-3">

                      <Vote size={26} />

                      <h2 className="text-h3 font-extrabold">

                        Condiciones del grupo

                      </h2>

                    </div>

                    <p>

                      La votación ya finalizó.
                      Las familias eligieron la siguiente
                      referencia para sus aportes.

                    </p>

                    <div className="rounded-control bg-superficie p-5">

                      <p className="font-extrabold">

                        {catalogo[votacion.indiceElegido].nombre}

                      </p>

                      <p className="text-h1 font-extrabold">

                        {describirCantidad(
                          votacion.indiceElegido,
                          votacion.cantidadUnidades,
                        )}

                      </p>

                    </div>

                    <label className="flex cursor-pointer items-start gap-3 rounded-control bg-superficie/80 p-4">

                      <input
                        type="checkbox"
                        disabled={guardando}
                        checked={aceptaCondiciones}
                        onChange={(e) =>
                          setAceptaCondiciones(
                            e.target.checked,
                          )
                        }
                        className="mt-1 h-5 w-5 shrink-0 accent-confeti-turquesa"
                      />

                      <span className="font-bold">

                        Acepto el índice y la cantidad
                        establecidos por el grupo
                        para este ciclo lectivo.

                      </span>

                    </label>

                  </section>

                )}

                {/* Actualización de aportes */}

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

                      El importe en pesos de cada aporte
                      se calculará e informará el día
                      anterior al cumpleaños, según el
                      valor vigente del índice elegido.

                    </p>

                  </div>

                  <p>

                    Una vez informado, el importe quedará
                    fijo para esa colecta.

                  </p>

                  <p className="text-caption text-texto-suave">

                    Se establece una referencia de valor,
                    no un monto fijo en pesos.

                  </p>

                </section>

                {/* Confirmar ingreso */}

                <button
                  type="button"
                  onClick={confirmarIngreso}
                  disabled={
                    guardando ||
                    hijosIds.length === 0 ||
                    (abierta && !seleccion) ||
                    (
                      cerrada &&
                      (
                        !aceptaCondiciones ||
                        !votacion.indiceElegido ||
                        votacion.cantidadUnidades === null
                      )
                    )
                  }
                  className="flex min-h-14 w-full items-center justify-center gap-2 rounded-full bg-confeti-turquesa px-5 font-extrabold text-tinta disabled:cursor-not-allowed disabled:opacity-50"
                >

                  <CheckCircle size={22} />

                  {guardando
                    ? 'Ingresando al grupo...'
                    : abierta
                      ? 'Confirmar mi voto e ingresar'
                      : 'Aceptar condiciones e ingresar'}

                </button>

                {error && (

                  <div
                    role="alert"
                    className="rounded-control bg-error-bg p-4 text-error"
                  >

                    {error}

                  </div>

                )}

              </>

            )}

          </>

        )}

        {/* Ingreso exitoso */}

        {resultado && (

          <>

            <section className="flex flex-col gap-4 rounded-card bg-confeti-turquesa/25 p-6">

              <div className="flex items-center gap-3">

                <CheckCircle size={30} />

                <h2 className="text-h2 font-extrabold">

                  {resultado.grupo.nombre}

                </h2>

              </div>

              <p>

                Te incorporaste correctamente
                al grupo de cumpleaños.

              </p>

              {resultado.votacion.miVoto && (

                <div className="rounded-control bg-superficie p-4">

                  <p className="text-caption font-bold">

                    Tu voto quedó registrado

                  </p>

                  <p className="mt-1 text-h3 font-extrabold">

                    {catalogo[
                      resultado.votacion.miVoto
                    ].nombre}

                  </p>

                  {resultado.votacion.estado === 'abierta' && (

                    <p className="mt-2 text-caption">

                      Podés modificarlo hasta el cierre
                      de la votación.

                    </p>

                  )}

                </div>

              )}

              {resultado.votacion.estado === 'cerrada' && (

                <div className="rounded-control bg-superficie p-4 font-bold">

                  Aceptaste las condiciones vigentes
                  del grupo.

                </div>

              )}

            </section>

            <Link
              to={`/grupos/${resultado.grupo.id}`}
              className="flex min-h-14 items-center justify-center gap-2 rounded-full bg-confeti-turquesa px-5 font-extrabold"
            >

              <Users size={22} />

              Ir a mi grupo

            </Link>

            <Link
              to="/mis-grupos"
              className="text-center font-bold underline underline-offset-4"
            >

              Ver todos mis grupos

            </Link>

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
