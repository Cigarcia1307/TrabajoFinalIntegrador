import { useEffect, useState } from 'react'
import type { FormEvent } from 'react'
import { Link } from 'react-router'
import {
  ArrowLeft,
  User,
  Mail,
  Phone,
  Save,
  CheckCircle,
  Lock,
} from 'lucide-react'

import { LogoRueda } from '../../../components/marca/LogoRueda'
import { MenuPerfil } from '../../auth/components/MenuPerfil'

import {
  obtenerMiCuenta,
  actualizarMiCuenta,
} from '../../../services/cuenta'

import type { Participante } from '../../../types/api'

const estiloInput =
  'w-full rounded-control border border-borde-control bg-superficie p-3 font-normal text-tinta'

export function MisDatosCuentaPage() {

  const [cuenta, setCuenta] =
    useState<Participante | null>(null)

  const [nombre, setNombre] = useState('')
  const [apellido, setApellido] = useState('')
  const [telefono, setTelefono] = useState('')

  const [cargando, setCargando] = useState(true)
  const [guardando, setGuardando] = useState(false)

  const [error, setError] = useState('')
  const [mensaje, setMensaje] = useState('')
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
          setNombre(datos.nombre)
          setApellido(datos.apellido)
          setTelefono(datos.telefono ?? '')

        }

      } catch (err) {

        if (vigente) {

          setError(
            err instanceof Error
              ? err.message
              : 'No pudimos cargar tus datos.',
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

  const hayCambios = cuenta !== null && (
    nombre.trim() !== cuenta.nombre ||
    apellido.trim() !== cuenta.apellido ||
    telefono.trim() !== (cuenta.telefono ?? '')
  )

  async function guardarDatos(
    evento: FormEvent<HTMLFormElement>,
  ) {

    evento.preventDefault()

    if (!cuenta || guardando || !hayCambios) return

    setError('')
    setMensaje('')

    if (!nombre.trim() || !apellido.trim()) {

      setError('El nombre y el apellido son obligatorios.')

      return
    }

    setGuardando(true)

    try {

      // Recuperamos los datos actuales para conservar
      // el CBU o alias al actualizar la cuenta.

      const cuentaActual = await obtenerMiCuenta()

      const respuesta = await actualizarMiCuenta({

        nombre: nombre.trim(),
        apellido: apellido.trim(),
        telefono: telefono.trim(),
        cbuAlias: cuentaActual.cbuAlias ?? '',

      })

      setCuenta(respuesta)
      setNombre(respuesta.nombre)
      setApellido(respuesta.apellido)
      setTelefono(respuesta.telefono ?? '')

      setMensaje('¡Tus datos se actualizaron correctamente!')

    } catch (err) {

      setError(
        err instanceof Error
          ? err.message
          : 'No pudimos guardar tus datos.',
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

              Mi cuenta

            </p>

            <h1 className="text-h1 font-extrabold">

              Mis datos personales

            </h1>

            <p>

              Mantené actualizada tu información.

            </p>

          </div>

        </section>

        {/* Cargando */}

        {cargando && (

          <p
            role="status"
            className="py-6 text-center text-texto-suave"
          >

            Cargando tus datos...

          </p>

        )}

        {/* Errores */}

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

        {!cargando && cuenta && (

          <form
            onSubmit={guardarDatos}
            className="flex flex-col gap-5"
          >

            {/* Nombre y apellido */}

            <section className="flex flex-col gap-4 rounded-card bg-confeti-lila/25 p-5">

              <div className="flex items-center gap-3">

                <span className="flex h-12 w-12 items-center justify-center rounded-control bg-confeti-lila">

                  <User size={26} />

                </span>

                <h2 className="text-h3 font-extrabold">

                  Información personal

                </h2>

              </div>

              <label className="flex flex-col gap-2 font-bold">

                Nombre

                <input
                  type="text"
                  required
                  autoComplete="given-name"
                  disabled={guardando}
                  value={nombre}
                  onChange={(e) => {
                    setNombre(e.target.value)
                    setMensaje('')
                  }}
                  className={estiloInput}
                />

              </label>

              <label className="flex flex-col gap-2 font-bold">

                Apellido

                <input
                  type="text"
                  required
                  autoComplete="family-name"
                  disabled={guardando}
                  value={apellido}
                  onChange={(e) => {
                    setApellido(e.target.value)
                    setMensaje('')
                  }}
                  className={estiloInput}
                />

              </label>

            </section>

            {/* Correo electrónico */}

            <section className="flex flex-col gap-4 rounded-card bg-confeti-mostaza/25 p-5">

              <div className="flex items-center gap-3">

                <span className="flex h-12 w-12 items-center justify-center rounded-control bg-confeti-mostaza">

                  <Mail size={26} />

                </span>

                <h2 className="text-h3 font-extrabold">

                  Correo electrónico

                </h2>

              </div>

              <div className="flex items-center gap-3 rounded-control bg-superficie/80 p-4">

                <span className="min-w-0 flex-1 break-all font-bold">

                  {cuenta.email}

                </span>

                <Lock size={20} className="shrink-0 text-texto-suave" />

              </div>

              <p className="text-caption text-texto-suave">

                Es el correo que utilizás para iniciar sesión.
                No puede modificarse desde esta pantalla.

              </p>

            </section>

            {/* Teléfono */}

            <section className="flex flex-col gap-4 rounded-card bg-confeti-turquesa/25 p-5">

              <div className="flex items-center gap-3">

                <span className="flex h-12 w-12 items-center justify-center rounded-control bg-confeti-turquesa">

                  <Phone size={26} />

                </span>

                <h2 className="text-h3 font-extrabold">

                  Teléfono de contacto

                </h2>

              </div>

              <label className="flex flex-col gap-2 font-bold">

                Teléfono (opcional)

                <input
                  type="tel"
                  autoComplete="tel"
                  disabled={guardando}
                  value={telefono}
                  onChange={(e) => {
                    setTelefono(e.target.value)
                    setMensaje('')
                  }}
                  placeholder="Ej.: 351 1234567"
                  className={estiloInput}
                />

              </label>

            </section>

            {/* Guardar */}

            <button
              type="submit"
              disabled={
                guardando ||
                !hayCambios ||
                !nombre.trim() ||
                !apellido.trim()
              }
              className="flex min-h-14 w-full items-center justify-center gap-2 rounded-full bg-confeti-turquesa px-5 font-extrabold text-tinta transition-colors hover:bg-confeti-turquesa/80 disabled:cursor-not-allowed disabled:opacity-50"
            >

              <Save size={22} />

              {guardando
                ? 'Guardando...'
                : 'Guardar mis datos'}

            </button>

          </form>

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