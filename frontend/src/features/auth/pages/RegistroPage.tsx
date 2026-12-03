
import { useState } from 'react'
import { useNavigate } from 'react-router'
import { FondoConfeti } from '../../../components/marca/FondoConfeti'
import { LogoRueda } from '../../../components/marca/LogoRueda'
import { Boton, CampoContrasena, Card } from '../../../components/ui'
import { registrarse } from '../../../services/auth'

export function RegistroPage() {
  const navigate = useNavigate()

  const [datos, setDatos] = useState({
    tokenInvitacion: '',
    nombre: '',
    apellido: '',
    email: '',
    password: '',
    telefono: '',
    cbuAlias: '',
  })

  const [error, setError] = useState('')
  const [cargando, setCargando] = useState(false)

  function cambiar(e: React.ChangeEvent<HTMLInputElement>) {
    setDatos({ ...datos, [e.target.name]: e.target.value })
  }

  async function enviar(e: React.FormEvent<HTMLFormElement>) {
    e.preventDefault()
    setError('')
    setCargando(true)

    try {
      await registrarse(datos)
      navigate('/', { replace: true })
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Error al registrarse.')
    } finally {
      setCargando(false)
    }
  }

  return (
      <FondoConfeti>
        <LogoRueda />

        <Card
        className="w-full"
        // Sombra más marcada que la del resto de las cards: es la pieza principal de la pantalla.
        style={{ boxShadow: '0 2px 6px rgb(46 39 36 / 0.08), 0 18px 44px rgb(46 39 36 / 0.16)' }}
      >
          <form onSubmit={enviar} className="flex flex-col gap-4">
            <h1 className="text-h2 font-bold text-tinta">
              Crear cuenta
            </h1>

            {[
              ['tokenInvitacion', 'Código de invitación'],
              ['nombre', 'Nombre'],
              ['apellido', 'Apellido'],
              ['email', 'Email'],
              ['password', 'Contraseña'],
              ['telefono', 'Teléfono'],
              ['cbuAlias', 'CBU o alias'],
            ].map(([name, label]) => (
                <label key={name} className="flex flex-col gap-2">
                  {label}

                  {name === 'password' ? (
                      <CampoContrasena
                          name={name}
                          required
                          minLength={8}
                          autoComplete="new-password"
                          value={datos.password}
                          onChange={cambiar}
                          className="rounded-control border border-borde-control bg-superficie p-3"
                      />
                  ) : (
                      <input
                          name={name}
                          type={name === 'email' ? 'email' : 'text'}
                          required={!['telefono', 'cbuAlias'].includes(name)}
                          value={datos[name as keyof typeof datos]}
                          onChange={cambiar}
                          className="rounded-control border border-borde-control bg-superficie p-3"
                      />
                  )}

                  {name === 'password' && (
                      <p className="text-body text-texto-suave">
                        La contraseña debe tener al menos 8 caracteres.
                      </p>
                  )}
                </label>
            ))}

            {error && (
                <p role="alert" className="text-error">
                  {error}
                </p>
            )}

            <Boton type="submit" anchoCompleto disabled={cargando}>
              {cargando ? 'Registrando...' : 'Crear cuenta'}
            </Boton>

            <button
                type="button"
                onClick={() => navigate('/login')}
                className="text-center text-body text-tinta underline hover:opacity-70"
            >
              Volver a iniciar sesión
            </button>
          </form>
        </Card>
      </FondoConfeti>
  )
}
