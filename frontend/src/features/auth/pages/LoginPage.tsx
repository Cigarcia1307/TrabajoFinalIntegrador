import { useState } from 'react'
import { useNavigate, useSearchParams } from 'react-router'
import { LogoRueda } from '../../../components/marca/LogoRueda'
import { Boton, Card } from '../../../components/ui'
import { iniciarSesion } from '../../../services/auth'

export function LoginPage() {
  const navigate = useNavigate()
  const [searchParams] = useSearchParams()

  const destino = searchParams.get('destino')

  const siguienteRuta =
    destino === 'crear'
      ? '/crear-grupo'
      : destino === 'ingresar'
        ? '/ingresar-grupo'
        : '/mis-grupos'

  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [mostrarPassword, setMostrarPassword] = useState(false)
  const [error, setError] = useState('')
  const [cargando, setCargando] = useState(false)

  async function handleSubmit(e: React.FormEvent<HTMLFormElement>) {
    e.preventDefault()
    setError('')
    setCargando(true)

    try {
      await iniciarSesion({
        email: email.trim().toLowerCase(),
        password,
      })

      navigate(siguienteRuta, { replace: true })
    } catch (err) {
      setError(
        err instanceof Error
          ? err.message
          : 'Error al iniciar sesión.',
      )
    } finally {
      setCargando(false)
    }
  }

  return (
    <main className="relative isolate flex min-h-dvh flex-col items-center justify-center overflow-hidden bg-crema px-5 py-10">

      {/* Círculos decorativos */}
      <div
        aria-hidden="true"
        className="pointer-events-none absolute inset-0 -z-10 overflow-hidden"
      >
        <div className="absolute -left-24 -top-24 h-72 w-72 rounded-full bg-confeti-mostaza/45" />

        <div className="absolute -right-20 top-10 h-56 w-56 rounded-full bg-confeti-lila/40" />

        <div className="absolute -bottom-24 -right-20 h-80 w-80 rounded-full bg-confeti-turquesa/30" />

        <div className="absolute -left-16 bottom-12 h-48 w-48 rounded-full bg-confeti-coral/35" />

        <div className="absolute left-[18%] top-[30%] h-5 w-5 rounded-full bg-confeti-cielo" />

        <div className="absolute right-[16%] top-[38%] h-4 w-4 rounded-full bg-confeti-mostaza" />
      </div>

      <div className="flex w-full max-w-md flex-col items-center gap-6">

        <LogoRueda />

        <Card className="w-full shadow-elevado">

          <form
            onSubmit={handleSubmit}
            className="flex flex-col gap-5 p-2 sm:p-4"
          >

            {/* Encabezado */}
            <div className="flex flex-col items-center gap-3 text-center">

              <span className="flex h-14 w-14 items-center justify-center rounded-full bg-confeti-lila text-tinta">
                <svg
                  aria-hidden="true"
                  viewBox="0 0 24 24"
                  className="h-7 w-7"
                  fill="none"
                  stroke="currentColor"
                  strokeWidth="1.8"
                  strokeLinecap="round"
                  strokeLinejoin="round"
                >
                  <circle cx="12" cy="7" r="4" />
                  <path d="M4 21v-2a8 8 0 0 1 16 0v2" />
                </svg>
              </span>

              <p className="text-caption font-bold uppercase tracking-widest text-texto-suave">
                Sigamos celebrando
              </p>

              <h1 className="text-h1 font-extrabold text-tinta">
                ¡Qué bueno verte!
              </h1>

              <p className="text-body text-texto-suave">
                Iniciá sesión para acceder a tus grupos
                y compartir nuevas alegrías.
              </p>

            </div>

            {/* Correo electrónico */}
            <label className="flex flex-col gap-2">

              <span className="font-bold text-tinta">
                Correo electrónico
              </span>

              <input
                type="email"
                required
                autoComplete="email"
                value={email}
                onChange={(e) => setEmail(e.target.value)}
                className="w-full rounded-control border border-borde-control bg-superficie p-3 text-body text-tinta"
                placeholder="tu@email.com"
              />

            </label>

            {/* Contraseña */}
            <label className="flex flex-col gap-2">

              <span className="font-bold text-tinta">
                Contraseña
              </span>

              <span className="relative block">

                <input
                  type={mostrarPassword ? 'text' : 'password'}
                  required
                  autoComplete="current-password"
                  value={password}
                  onChange={(e) => setPassword(e.target.value)}
                  className="w-full rounded-control border border-borde-control bg-superficie p-3 pr-20 text-body text-tinta"
                  placeholder="Tu contraseña"
                />

                <button
                  type="button"
                  onClick={() =>
                    setMostrarPassword((anterior) => !anterior)
                  }
                  className="absolute inset-y-0 right-3 text-caption font-bold text-tinta"
                >
                  {mostrarPassword ? 'Ocultar' : 'Mostrar'}
                </button>

              </span>

            </label>

            {/* Mensaje de error */}
            {error && (
              <p
                role="alert"
                className="rounded-control bg-error-bg p-3 text-caption font-semibold text-error"
              >
                {error}
              </p>
            )}

            <Boton
              type="submit"
              anchoCompleto
              disabled={cargando}
            >
              {cargando ? 'Ingresando...' : 'Iniciar sesión'}
            </Boton>

            {/* Crear cuenta */}
            <div className="flex flex-col items-center gap-1 border-t border-borde pt-4">

              <p className="text-caption text-texto-suave">
                ¿Todavía no tenés una cuenta?
              </p>

              <Boton
                variante="texto"
                onClick={() =>
                  navigate(
                    destino === 'crear' || destino === 'ingresar'
                      ? `/registro?destino=${destino}`
                      : '/registro',
                  )
                }
              >
                Crear mi cuenta
              </Boton>

            </div>

          </form>

        </Card>

        <Boton
          variante="texto"
          onClick={() => navigate('/')}
        >
          ← Volver al inicio
        </Boton>

        <div className="flex items-center gap-2" aria-hidden="true">
          <span className="h-3 w-3 rounded-full bg-confeti-mostaza" />
          <span className="h-3 w-3 rounded-full bg-confeti-turquesa" />
          <span className="h-3 w-3 rounded-full bg-confeti-coral" />
          <span className="h-3 w-3 rounded-full bg-confeti-lila" />
          <span className="h-3 w-3 rounded-full bg-confeti-cielo" />
        </div>

        <p className="text-center text-caption font-semibold text-texto-suave">
          Pequeños aportes, grandes alegrías.
        </p>

      </div>

    </main>
  )
}