import { useEffect, useState } from 'react'
import type { FormEvent } from 'react'
import { Link } from 'react-router'
import {
  ArrowLeft,
  Wallet,
  Save,
  CheckCircle,
  Info,
} from 'lucide-react'

import { LogoRueda } from '../../../components/marca/LogoRueda'
import { MenuPerfil } from '../../auth/components/MenuPerfil'

import {
  obtenerMiCuenta,
  actualizarMiCuenta,
} from '../../../services/cuenta'

import type { Participante } from '../../../types/api'

export function MisDatosCobroPage() {

  const [cuenta, setCuenta] =
    useState<Participante | null>(null)

  const [cbuAlias, setCbuAlias] = useState('')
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
          setCbuAlias(datos.cbuAlias ?? '')
        }

      } catch (err) {

        if (vigente) {
          setError(
            err instanceof Error
              ? err.message
              : 'No pudimos cargar tus datos de cobro.',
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

  const hayCambios =
    cuenta !== null &&
    cbuAlias.trim() !== (cuenta.cbuAlias ?? '')

  async function guardarDatos(
    evento: FormEvent<HTMLFormElement>,
  ) {

    evento.preventDefault()

    if (!cuenta || guardando || !hayCambios) return

    setError('')
    setMensaje('')

    const valor = cbuAlias.trim()

    if (valor) {

      const esNumerico = /^\d+$/.test(valor)

      const esValido = esNumerico
        ? /^\d{22}$/.test(valor)
        : /^[a-zA-Z0-9.-]{6,20}$/.test(valor)

      if (!esValido) {

        setError(
          'Ingresá un CBU o CVU de 22 dígitos, o un alias válido de entre 6 y 20 caracteres.',
        )

        return
      }
    }

    setGuardando(true)

    try {

      const cuentaActual = await obtenerMiCuenta()

      const respuesta = await actualizarMiCuenta({

        nombre: cuentaActual.nombre,
        apellido: cuentaActual.apellido,
        telefono: cuentaActual.telefono ?? '',
        cbuAlias: valor,

      })

      setCuenta(respuesta)
      setCbuAlias(respuesta.cbuAlias ?? '')

      setMensaje(
        '¡Tus datos de cobro se actualizaron correctamente!',
      )

    } catch (err) {

      setError(
        err instanceof Error
          ? err.message
          : 'No pudimos guardar tus datos de cobro.',
      )

    } finally {

      setGuardando(false)

    }
  }

  return (

    <main className="min-h-dvh bg-crema px-5 py-8">

      <div className="mx-auto flex w-full max-w-2xl flex-col gap-6">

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

              Mis datos de cobro

            </h1>

            <p>

              Prepará tus datos para recibir los aportes.

            </p>

          </div>

        </section>

        {cargando && (

          <p
            role="status"
            className="py-6 text-center text-texto-suave"
          >

            Cargando tus datos...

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

            {/* Datos bancarios */}

            <section className="flex flex-col gap-4 rounded-card bg-confeti-turquesa/25 p-5">

              <div className="flex items-center gap-3">

                <span className="flex h-12 w-12 shrink-0 items-center justify-center rounded-control bg-confeti-turquesa">

                  <Wallet size={26} />

                </span>

                <h2 className="text-h3 font-extrabold">

                  Datos para transferencias

                </h2>

              </div>

              <p>

                Registrá el CBU, CVU o alias de la cuenta
                donde querés recibir los aportes.

              </p>

              <label className="flex flex-col gap-2 font-bold">

                CBU, CVU o alias

                <input
                  type="text"
                  autoComplete="off"
                  autoCapitalize="none"
                  spellCheck={false}
                  disabled={guardando}
                  maxLength={22}
                  value={cbuAlias}
                  onChange={(e) => {
                    setCbuAlias(e.target.value)
                    setMensaje('')
                    setError('')
                  }}
                  placeholder="Ej.: mi.alias.banco"
                  className="w-full rounded-control border border-borde-control bg-superficie p-3 font-normal text-tinta"
                />

              </label>

              <p className="text-caption text-texto-suave">

                Podés actualizar estos datos cuando
                lo necesites.

              </p>

            </section>

            {/* Información */}

            <section className="flex flex-col gap-3 rounded-card bg-confeti-lila/25 p-5">

              <div className="flex items-center gap-3">

                <Info size={24} className="shrink-0" />

                <h2 className="text-h3 font-extrabold">

                  ¿Para qué necesitamos estos datos?

                </h2>

              </div>

              <p>

                Cuando te corresponda recaudar una colecta,
                las familias necesitarán tus datos de cobro
                para realizar sus transferencias.

              </p>

              <p>

                No es obligatorio completarlos al registrarte
                ni para ingresar a un grupo.

              </p>

              <p className="rounded-control bg-superficie/80 p-4 font-bold">

                Verificá que los datos sean correctos
                antes de guardarlos.

              </p>

            </section>

            <button
              type="submit"
              disabled={guardando || !hayCambios}
              className="flex min-h-14 w-full items-center justify-center gap-2 rounded-full bg-confeti-turquesa px-5 font-extrabold text-tinta transition-colors hover:bg-confeti-turquesa/80 disabled:cursor-not-allowed disabled:opacity-50"
            >

              <Save size={22} />

              {guardando
                ? 'Guardando...'
                : 'Guardar datos de cobro'}

            </button>

          </form>

        )}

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