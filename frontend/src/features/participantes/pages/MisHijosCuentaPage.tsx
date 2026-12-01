import { useEffect, useState } from 'react'
import type { FormEvent } from 'react'
import { Link, useLocation, useNavigate } from 'react-router'
import {
  ArrowLeft,
  Cake,
  Plus,
  CalendarDays,
  CheckCircle,
} from 'lucide-react'

import { LogoRueda } from '../../../components/marca/LogoRueda'
import { MenuPerfil } from '../../auth/components/MenuPerfil'

import {
  obtenerMiCuenta,
  agregarHijoAMiCuenta,
} from '../../../services/cuenta'

import type { Participante } from '../../../types/api'

const colores = [
  {
    fondo: 'bg-confeti-lila/25',
    icono: 'bg-confeti-lila',
  },
  {
    fondo: 'bg-confeti-turquesa/25',
    icono: 'bg-confeti-turquesa',
  },
  {
    fondo: 'bg-confeti-mostaza/25',
    icono: 'bg-confeti-mostaza',
  },
  {
    fondo: 'bg-confeti-coral/25',
    icono: 'bg-confeti-coral',
  },
  {
    fondo: 'bg-confeti-cielo/25',
    icono: 'bg-confeti-cielo',
  },
]

export function MisHijosCuentaPage() {
  const location = useLocation()
  const navigate = useNavigate()
  const origen = location.state?.origen
  const volver = origen === '/ingresar-grupo' || origen === '/crear-grupo'
    ? origen
    : '/mis-grupos'
  const borrador = location.state?.borrador


  const [cuenta, setCuenta] =
    useState<Participante | null>(null)

  const [cargando, setCargando] = useState(true)
  const [guardando, setGuardando] = useState(false)

  const [nombre, setNombre] = useState('')
  const [fechaNacimiento, setFechaNacimiento] = useState('')

  const [error, setError] = useState('')
  const [mensaje, setMensaje] = useState('')
  const [intento, setIntento] = useState(0)

  const ahora = new Date()

  const hoy = [
    ahora.getFullYear(),
    String(ahora.getMonth() + 1).padStart(2, '0'),
    String(ahora.getDate()).padStart(2, '0'),
  ].join('-')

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

      } catch (err) {

        if (vigente) {
          setError(
            err instanceof Error
              ? err.message
              : 'No pudimos cargar tus hijos.',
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

  }, [intento])

  async function registrarHijo(
    evento: FormEvent<HTMLFormElement>,
  ) {

    evento.preventDefault()

    if (!cuenta || guardando) return

    setError('')
    setMensaje('')

    if (!nombre.trim() || !fechaNacimiento) {
      setError('Completá el nombre y la fecha de nacimiento.')
      return
    }

    if (fechaNacimiento > hoy) {
      setError('La fecha de nacimiento no puede ser futura.')
      return
    }

    setGuardando(true)

    try {

      const actualizada = await agregarHijoAMiCuenta({
        nombre: nombre.trim(),
        fechaNacimiento,
      })

      if (volver !== '/mis-grupos') {
        navigate(volver, { replace: true, state: { borrador } })
        return
      }

      setCuenta(actualizada)
      setNombre('')
      setFechaNacimiento('')
      setMensaje('¡Hijo registrado correctamente!')

    } catch (err) {

      setError(
        err instanceof Error
          ? err.message
          : 'No pudimos registrar a tu hijo.',
      )

    } finally {

      setGuardando(false)

    }
  }

  const hijos = cuenta?.hijos ?? []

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
          to={volver}
          state={{ borrador }}
          className="flex w-fit items-center gap-2 font-bold text-tinta hover:underline"
        >
          <ArrowLeft size={20} />
          {volver === '/ingresar-grupo' ? 'Volver a la invitación' : volver === '/crear-grupo' ? 'Volver a crear grupo' : 'Volver a mis grupos'}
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

            <p className="text-caption font-bold uppercase tracking-widest text-tinta">
              Pequeñas grandes alegrías
            </p>

            <h1 className="text-h1 font-extrabold text-tinta">
              Mis hijos
            </h1>

            <p className="text-body text-tinta">
              Cada cumpleaños es especial.
            </p>

          </div>

        </section>

        {/* Cargando */}

        {cargando && (
          <p role="status" className="py-6 text-center text-texto-suave">
            Cargando tus hijos...
          </p>
        )}

        {/* Mensajes */}

        {error && (

          <div className="flex flex-col gap-3 rounded-control bg-error-bg p-4">

            <p role="alert" className="text-error">
              {error}
            </p>

            {!cuenta && !cargando && (

              <button
                type="button"
                onClick={() => setIntento((valor) => valor + 1)}
                className="font-bold text-error underline"
              >
                Volver a intentar
              </button>

            )}

          </div>

        )}

        {mensaje && (

          <div
            role="status"
            className="flex items-center gap-3 rounded-control bg-confeti-turquesa/25 p-4 font-bold text-tinta"
          >
            <CheckCircle size={22} />
            {mensaje}
          </div>

        )}

        {!cargando && cuenta && (

          <>

            {/* Hijos registrados */}

            <section className="flex flex-col gap-4">

              <div className="flex items-center justify-between gap-3">

                <h2 className="text-h2 font-extrabold text-tinta">
                  Mis hijos registrados
                </h2>

                {hijos.length > 0 && (

                  <span className="rounded-full bg-confeti-lila/40 px-3 py-1 text-caption font-bold text-tinta">

                    {hijos.length}{' '}
                    {hijos.length === 1 ? 'hijo' : 'hijos'}

                  </span>

                )}

              </div>

              {hijos.length === 0 ? (

                <div className="relative isolate overflow-hidden rounded-card bg-confeti-lila/20 px-6 py-8 text-center">

                  <span
                    aria-hidden="true"
                    className="absolute -left-10 -top-10 -z-10 h-28 w-28 rounded-full bg-confeti-lila/30"
                  />

                  <span
                    aria-hidden="true"
                    className="absolute -bottom-8 -right-8 -z-10 h-28 w-28 rounded-full bg-confeti-turquesa/20"
                  />

                  <div className="flex flex-col items-center gap-4">

                    <span className="flex h-16 w-16 items-center justify-center rounded-full bg-confeti-mostaza text-tinta">

                      <Cake size={32} />

                    </span>

                    <h3 className="text-h3 font-extrabold text-tinta">
                      Todavía no registraste hijos
                    </h3>

                    <p className="max-w-md text-texto-suave">
                      Agregá sus datos para poder incluirlos
                      en tus grupos de cumpleaños.
                    </p>

                  </div>

                </div>

              ) : (

                <div className="grid gap-4 sm:grid-cols-2">

                  {hijos.map((hijo, indice) => {

                    const color =
                      colores[indice % colores.length]

                    return (

                      <article
                        key={hijo.id ?? `${hijo.nombre}-${indice}`}
                        className={`flex flex-col gap-4 rounded-card p-5 shadow-sutil ${color.fondo}`}
                      >

                        <span
                          className={`flex h-14 w-14 items-center justify-center rounded-control text-tinta ${color.icono}`}
                        >

                          <Cake size={28} />

                        </span>

                        <h3 className="break-words text-h3 font-extrabold text-tinta">
                          {hijo.nombre}
                        </h3>

                        <div className="flex items-center gap-3">

                          <CalendarDays
                            size={22}
                            className="shrink-0 text-tinta"
                          />

                          <div>

                            <p className="text-caption text-texto-suave">
                              Fecha de nacimiento
                            </p>

                            <p className="font-bold text-tinta">

                              {hijo.fechaNacimiento
                                ? hijo.fechaNacimiento
                                    .split('-')
                                    .reverse()
                                    .join('/')
                                : 'Sin registrar'}

                            </p>

                          </div>

                        </div>

                      </article>

                    )

                  })}

                </div>

              )}

            </section>

            {/* Formulario */}

            <section className="overflow-hidden rounded-card border border-borde bg-superficie shadow-sutil">

              <div className="flex items-center gap-3 bg-confeti-coral/40 p-5">

                <span className="flex h-12 w-12 items-center justify-center rounded-control bg-confeti-coral text-tinta">

                  <Plus size={26} />

                </span>

                <h2 className="text-h3 font-extrabold text-tinta">
                  Agregar un hijo
                </h2>

              </div>

              <form
                onSubmit={registrarHijo}
                className="flex flex-col gap-5 p-5 sm:p-6"
              >

                <label className="flex flex-col gap-2 font-bold text-tinta">

                  Nombre

                  <input
                    type="text"
                    required
                    maxLength={100}
                    value={nombre}
                    onChange={(e) => setNombre(e.target.value)}
                    placeholder="Ej.: Martina"
                    className="rounded-control border border-borde-control bg-superficie p-3 font-normal"
                  />

                </label>

                <label className="flex flex-col gap-2 font-bold text-tinta">

                  Fecha de nacimiento

                  <input
                    type="date"
                    required
                    max={hoy}
                    value={fechaNacimiento}
                    onChange={(e) =>
                      setFechaNacimiento(e.target.value)
                    }
                    className="w-full min-w-0 rounded-control border border-borde-control bg-superficie p-3 font-normal"
                  />

                </label>

                <button
                  type="submit"
                  disabled={
                    guardando ||
                    !nombre.trim() ||
                    !fechaNacimiento
                  }
                  className="flex min-h-14 w-full items-center justify-center gap-2 rounded-full bg-confeti-turquesa px-5 font-extrabold text-tinta transition-colors hover:bg-confeti-turquesa/80 disabled:cursor-not-allowed disabled:opacity-50"
                >

                  <Plus size={22} />

                  {guardando
                    ? 'Guardando...'
                    : 'Registrar hijo'}

                </button>

              </form>

            </section>

          </>

        )}

        {/* Pie de pantalla */}

        <footer className="flex flex-col items-center gap-3 border-t border-borde pt-6">

          <div className="flex items-center gap-2" aria-hidden="true">

            {colores.map((color) => (

              <span
                key={color.icono}
                className={`h-3 w-3 rounded-full ${color.icono}`}
              />

            ))}

          </div>

          <p className="text-center text-caption font-semibold text-texto-suave">
            Pequeños aportes, grandes alegrías.
          </p>

        </footer>

      </div>

    </main>

  )
}
