import { useEffect, useState } from 'react'
import { useNavigate } from 'react-router'
import { LogoRueda } from '../../../components/marca/LogoRueda'
import { Boton, Card } from '../../../components/ui'
import { MenuPerfil } from '../../auth/components/MenuPerfil'
import { obtenerMiCuenta } from '../../../services/cuenta'
import { obtenerMisGrupos } from '../../../services/grupos'
import type { Grupo } from '../../../services/grupos'

const colores = [
  'bg-confeti-mostaza',
  'bg-confeti-lila',
  'bg-confeti-turquesa',
  'bg-confeti-coral',
  'bg-confeti-cielo',
]

export function MisGruposPage() {
  const navigate = useNavigate()

  const [nombre, setNombre] = useState('')
  const [apellido, setApellido] = useState('')
  const [grupos, setGrupos] = useState<Grupo[]>([])
  const [cargando, setCargando] = useState(true)
  const [error, setError] = useState('')
  const [intento, setIntento] = useState(0)

  useEffect(() => {
    let vigente = true

    async function cargarDatos() {
      setCargando(true)
      setError('')

      try {
        const [cuenta, misGrupos] = await Promise.all([
          obtenerMiCuenta(),
          obtenerMisGrupos(),
        ])

        if (vigente) {
          setNombre(cuenta.nombre)
          setApellido(cuenta.apellido)
          setGrupos(misGrupos)
        }
      } catch (err) {
        if (vigente) {
          setError(
            err instanceof Error
              ? err.message
              : 'No pudimos cargar tus grupos.',
          )
        }
      } finally {
        if (vigente) {
          setCargando(false)
        }
      }
    }

    cargarDatos()

    return () => {
      vigente = false
    }
  }, [intento])

  return (
    <main className="min-h-dvh bg-crema px-5 py-8">

      <div className="mx-auto flex w-full max-w-2xl flex-col gap-7">

        {/* Encabezado */}
        <header className="flex items-center justify-between gap-4">

          <div className="origin-left scale-110">
            <LogoRueda />
          </div>

          <MenuPerfil
            nombre={nombre}
            apellido={apellido}
          />

        </header>

        {/* Saludo personalizado */}
        <section className="relative isolate overflow-hidden rounded-panel bg-confeti-mostaza/55 p-6">

          <div
            aria-hidden="true"
            className="pointer-events-none absolute inset-0 -z-10"
          >
            <span className="absolute -right-10 -top-12 h-32 w-32 rounded-full bg-confeti-coral" />

            <span className="absolute -bottom-10 -right-8 h-28 w-28 rounded-full bg-confeti-turquesa" />

            <span className="absolute right-24 top-12 h-7 w-7 rounded-full bg-confeti-lila" />

            <span className="absolute bottom-5 right-32 h-3 w-3 rounded-full bg-superficie" />
          </div>

          <div className="flex flex-col gap-2 pr-20 sm:pr-32">

            <p className="text-caption font-bold uppercase tracking-widest text-tinta">
              Celebremos juntos
            </p>

            <h1 className="break-words text-h1 font-extrabold text-tinta">
              {nombre ? `¡Hola, ${nombre}!` : '¡Bienvenido!'}
            </h1>

            <p className="text-body text-tinta">
              Sigamos compartiendo alegrías.
            </p>

          </div>

        </section>

        {/* Mis grupos */}
        <section className="flex flex-col gap-4">

          <div className="flex items-center justify-between">

            <h2 className="text-h2 font-extrabold text-tinta">
              Mis grupos
            </h2>

            {!cargando && !error && grupos.length > 0 && (
              <span className="rounded-full bg-confeti-turquesa/40 px-3 py-1 text-caption font-bold text-tinta">
                {grupos.length}{' '}
                {grupos.length === 1 ? 'grupo' : 'grupos'}
              </span>
            )}

          </div>

          {/* Estado de carga */}
          {cargando && (
            <Card>
              <div
                role="status"
                className="flex flex-col items-center gap-4 py-6"
              >
                <div
                  aria-hidden="true"
                  className="h-9 w-9 animate-spin rounded-full border-4 border-borde border-t-confeti-turquesa"
                />

                <p className="text-texto-suave">
                  Cargando tus grupos...
                </p>
              </div>
            </Card>
          )}

          {/* Estado de error */}
          {!cargando && error && (
            <Card>
              <div className="flex flex-col gap-4">

                <p
                  role="alert"
                  className="rounded-control bg-error-bg p-3 text-error"
                >
                  {error}
                </p>

                <Boton
                  variante="secundario"
                  anchoCompleto
                  onClick={() => setIntento((valor) => valor + 1)}
                >
                  Volver a intentar
                </Boton>

              </div>
            </Card>
          )}

          {/* Cuenta sin grupos */}
          {!cargando && !error && grupos.length === 0 && (

            <div className="relative isolate overflow-hidden rounded-card border border-confeti-lila/30 bg-confeti-lila/15 shadow-sutil">

              {/* Decoración suave */}
              <div
                aria-hidden="true"
                className="pointer-events-none absolute inset-0 -z-10"
              >
                <span className="absolute -left-10 -top-12 h-32 w-32 rounded-full bg-confeti-lila/25" />

                <span className="absolute -right-8 -top-8 h-24 w-24 rounded-full bg-confeti-lila/25" />

                <span className="absolute -bottom-12 -right-8 h-32 w-32 rounded-full bg-confeti-turquesa/15" />

                <span className="absolute left-[20%] top-16 h-3 w-3 rounded-full bg-confeti-mostaza" />

                <span className="absolute right-[20%] top-20 h-4 w-4 rounded-full bg-confeti-turquesa" />

                <span className="absolute right-[15%] top-10 h-2 w-2 rounded-full bg-confeti-coral" />
              </div>

              <div className="flex flex-col items-center gap-4 px-6 py-9 text-center">

                <span className="flex h-20 w-20 items-center justify-center rounded-full bg-confeti-mostaza/65 text-tinta">

                  <svg
                    aria-hidden="true"
                    viewBox="0 0 24 24"
                    className="h-10 w-10"
                    fill="none"
                    stroke="currentColor"
                    strokeWidth="1.6"
                    strokeLinecap="round"
                    strokeLinejoin="round"
                  >
                    <rect x="3" y="9" width="18" height="4" rx="1" />
                    <path d="M5 13v8h14v-8M12 9v12" />
                    <path d="M12 9H7.5a2.5 2.5 0 1 1 2.5-2.5L12 9Z" />
                    <path d="M12 9h4.5A2.5 2.5 0 1 0 14 6.5L12 9Z" />
                  </svg>

                </span>

                <h3 className="text-h3 font-extrabold text-tinta">
                  ¡Empecemos a celebrar!
                </h3>

                <p className="max-w-md text-body text-texto-suave">
                  Todavía no pertenecés a ningún grupo.
                  Creá tu propia rueda de cumpleaños o
                  sumate a una mediante una invitación.
                </p>

              </div>

            </div>
          )}

          {/* Listado de grupos */}
          {!cargando && !error && grupos.map((grupo, indice) => (

            <button
              key={grupo.id}
              type="button"
              onClick={() => navigate(`/grupos/${grupo.id}`)}
              className="relative flex w-full items-center gap-4 overflow-hidden rounded-card border border-borde bg-superficie p-4 pl-5 text-left shadow-sutil transition-shadow hover:shadow-elevado"
            >

              <span
                aria-hidden="true"
                className={`absolute inset-y-0 left-0 w-1.5 ${
                  colores[indice % colores.length]
                }`}
              />

              <span
                className={`flex h-14 w-14 shrink-0 items-center justify-center rounded-control text-tinta ${
                  colores[indice % colores.length]
                }`}
              >

                <svg
                  aria-hidden="true"
                  viewBox="0 0 24 24"
                  className="h-7 w-7"
                  fill="none"
                  stroke="currentColor"
                  strokeWidth="1.7"
                  strokeLinecap="round"
                  strokeLinejoin="round"
                >
                  <path d="M4 13h16v8H4zM3 21h18" />
                  <path d="M4 16c2 0 2-2 4-2s2 2 4 2 2-2 4-2 2 2 4 2" />
                  <path d="M8 13V9M12 13V9M16 13V9" />
                  <path d="M8 6V5M12 6V5M16 6V5" />
                </svg>

              </span>

              <span className="flex min-w-0 flex-1 flex-col gap-1">

                <span className="break-words text-lead font-extrabold text-tinta">
                  {grupo.nombre}
                </span>

                <span className="text-caption text-texto-suave">
                  Ver mi grupo de cumpleaños
                </span>

              </span>

              <svg
                aria-hidden="true"
                viewBox="0 0 24 24"
                className="h-6 w-6 shrink-0 text-tinta"
                fill="none"
                stroke="currentColor"
                strokeWidth="2"
                strokeLinecap="round"
                strokeLinejoin="round"
              >
                <path d="m9 18 6-6-6-6" />
              </svg>

            </button>

          ))}

        </section>

        {/* Acciones */}
        <section className="flex flex-col gap-3">

          <button
            type="button"
            onClick={() => navigate('/crear-grupo')}
            className="flex min-h-14 w-full items-center justify-center gap-2 rounded-full bg-confeti-turquesa px-6 font-extrabold text-tinta shadow-sutil transition-colors hover:bg-confeti-turquesa/80"
          >

            <svg
              aria-hidden="true"
              viewBox="0 0 24 24"
              className="h-6 w-6"
              fill="none"
              stroke="currentColor"
              strokeWidth="2"
              strokeLinecap="round"
            >
              <path d="M12 5v14M5 12h14" />
            </svg>

            Crear un grupo

          </button>

          <button
            type="button"
            onClick={() => navigate('/ingresar-grupo')}
            className="flex min-h-14 w-full items-center justify-center gap-2 rounded-full bg-confeti-lila px-6 font-extrabold text-tinta shadow-sutil transition-colors hover:bg-confeti-lila/80"
          >

            <svg
              aria-hidden="true"
              viewBox="0 0 24 24"
              className="h-6 w-6"
              fill="none"
              stroke="currentColor"
              strokeWidth="1.8"
              strokeLinecap="round"
              strokeLinejoin="round"
            >
              <rect x="3" y="5" width="18" height="14" rx="2" />
              <path d="m3 7 9 6 9-6" />
            </svg>

            Tengo una invitación

          </button>

        </section>

        {/* Pie de pantalla */}
        <footer className="flex flex-col items-center gap-3 border-t border-borde pt-6">

          <div className="flex items-center gap-2" aria-hidden="true">
            {colores.map((color) => (
              <span
                key={color}
                className={`h-3 w-3 rounded-full ${color}`}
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