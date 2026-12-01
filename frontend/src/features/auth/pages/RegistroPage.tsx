import { useState } from 'react'
import { useNavigate, useSearchParams } from 'react-router'
import { LogoRueda } from '../../../components/marca/LogoRueda'
import { Card, Boton } from '../../../components/ui'
import { registrarse } from '../../../services/auth'

export function RegistroPage() {
  const navigate = useNavigate()
  const [searchParams] = useSearchParams()

  const destino = searchParams.get('destino')

  const siguienteRuta =
    destino === 'crear'
      ? '/crear-grupo'
      : destino === 'ingresar'
        ? '/ingresar-grupo'
        : '/mis-grupos'

  const [datos, setDatos] = useState({
    nombre: '',
    apellido: '',
    email: '',
    password: '',
    telefono: '',
  })

  const [error, setError] = useState('')
  const [cargando, setCargando] = useState(false)

  function cambiar(e: React.ChangeEvent<HTMLInputElement>) {
    setDatos((anterior) => ({
      ...anterior,
      [e.target.name]: e.target.value,
    }))
  }

  async function enviar(e: React.FormEvent<HTMLFormElement>) {
    e.preventDefault()
    setError('')
    setCargando(true)

    try {
      await registrarse({
        nombre: datos.nombre.trim(),
        apellido: datos.apellido.trim(),
        email: datos.email.trim().toLowerCase(),
        password: datos.password,
        telefono: datos.telefono.trim(),
      })

      navigate(siguienteRuta, { replace: true })
    } catch (err) {
      setError(
        err instanceof Error
          ? err.message
          : 'Error al registrarse.',
      )
    } finally {
      setCargando(false)
    }
  }

  const campos = [
    {
      name: 'nombre',
      label: 'Nombre',
      type: 'text',
      placeholder: 'Tu nombre',
      autoComplete: 'given-name',
      required: true,
    },
    {
      name: 'apellido',
      label: 'Apellido',
      type: 'text',
      placeholder: 'Tu apellido',
      autoComplete: 'family-name',
      required: true,
    },
    {
      name: 'email',
      label: 'Correo electrónico',
      type: 'email',
      placeholder: 'tu@email.com',
      autoComplete: 'email',
      required: true,
    },
    {
      name: 'password',
      label: 'Contraseña',
      type: 'password',
      placeholder: 'Creá tu contraseña',
      autoComplete: 'new-password',
      required: true,
    },
    {
      name: 'telefono',
      label: 'Teléfono',
      type: 'tel',
      placeholder: 'Tu número de teléfono',
      autoComplete: 'tel',
      required: false,
    },
    
  ] as const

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

      <div className="flex w-full max-w-lg flex-col items-center gap-6">

        <LogoRueda />

        <Card className="w-full shadow-elevado">

          <form
            onSubmit={enviar}
            className="flex flex-col gap-5 p-2 sm:p-4"
          >

            {/* Encabezado */}
            <div className="flex flex-col items-center gap-3 text-center">

              <span className="flex h-14 w-14 items-center justify-center rounded-full bg-confeti-turquesa text-tinta">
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
                  <circle cx="10" cy="7" r="4" />
                  <path d="M3 21v-2a7 7 0 0 1 14 0v2" />
                  <path d="M19 8v6M16 11h6" />
                </svg>
              </span>

              <p className="text-caption font-bold uppercase tracking-widest text-texto-suave">
                Empecemos juntos
              </p>

              <h1 className="text-h1 font-extrabold text-tinta">
                Creá tu cuenta
              </h1>

              <p className="text-body text-texto-suave">
                Un solo registro para participar en todos
                tus grupos de cumpleaños.
              </p>

            </div>

            {/* Datos personales */}
            <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">

              {campos.map((campo) => (
                <label
                  key={campo.name}
                  className={`flex flex-col gap-2 ${
                    campo.name === 'nombre' ||
                    campo.name === 'apellido'
                      ? ''
                      : 'sm:col-span-2'
                  }`}
                >

                  <span className="font-bold text-tinta">
                    {campo.label}

                    {!campo.required && (
                      <span className="ml-2 text-caption font-normal text-texto-suave">
                        Opcional
                      </span>
                    )}
                  </span>

                  <input
                    name={campo.name}
                    type={campo.type}
                    required={campo.required}
                    minLength={
                      campo.name === 'password' ? 8 : undefined
                    }
                    autoComplete={campo.autoComplete}
                    placeholder={campo.placeholder}
                    value={datos[campo.name]}
                    onChange={cambiar}
                    className="w-full rounded-control border border-borde-control bg-superficie p-3 text-body text-tinta"
                  />

                  {campo.name === 'password' && (
                    <p className="text-caption text-texto-suave">
                      Debe tener al menos 8 caracteres.
                    </p>
                  )}

                  

                </label>
              ))}

            </div>

            {/* Mensajes de error */}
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
              {cargando ? 'Creando cuenta...' : 'Crear mi cuenta'}
            </Boton>

            {/* Acceso a una cuenta existente */}
            <div className="flex flex-col items-center gap-1 border-t border-borde pt-4">

              <p className="text-caption text-texto-suave">
                ¿Ya tenés una cuenta?
              </p>

              <Boton
                variante="texto"
                onClick={() =>
                  navigate(
                    destino === 'crear' || destino === 'ingresar'
                      ? `/login?destino=${destino}`
                      : '/login',
                  )
                }
              >
                Iniciar sesión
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