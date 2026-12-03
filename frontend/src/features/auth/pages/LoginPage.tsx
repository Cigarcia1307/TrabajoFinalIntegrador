
import { useState } from 'react'
import { useNavigate } from 'react-router'
import { FondoConfeti } from '../../../components/marca/FondoConfeti'
import { GrupoFamilias } from '../../../components/marca/GrupoFamilias'
import { LogoRueda } from '../../../components/marca/LogoRueda'
import { Boton, CampoContrasena, Card } from '../../../components/ui'
import { iniciarSesion } from '../../../services/auth'

export function LoginPage() {
  const navigate = useNavigate()
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [error, setError] = useState('')
  const [cargando, setCargando] = useState(false)

  async function handleSubmit(e: React.FormEvent<HTMLFormElement>) {
    e.preventDefault()
    setError('')
    setCargando(true)

    try {
      await iniciarSesion({ email, password })
      navigate('/', { replace: true })
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Error al iniciar sesión.')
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
        <form onSubmit={handleSubmit} className="flex flex-col gap-5 p-2 sm:p-4">
          <div className="flex flex-col items-center gap-3 text-center">
            <GrupoFamilias />
            <p className="text-caption font-bold uppercase tracking-widest text-texto-suave">
              Sigamos celebrando
            </p>
            <h1 className="text-h1 font-extrabold text-tinta">¡Qué bueno verte!</h1>
            <p className="text-body text-texto-suave">Iniciá sesión para ver las colectas de tu grupo.</p>
          </div>

          <label className="flex flex-col gap-2">
            <span className="font-bold text-tinta">Email</span>
            <input
              type="email"
              required
              value={email}
              onChange={(e) => setEmail(e.target.value)}
              className="w-full rounded-control border border-borde-control bg-superficie p-3 text-body text-tinta"
              placeholder="tu@email.com"
            />
          </label>

          <label className="flex flex-col gap-2">
            <span className="font-bold text-tinta">Contraseña</span>
            <CampoContrasena
              required
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              autoComplete="current-password"
              className="rounded-control border border-borde-control bg-superficie p-3 text-body text-tinta"
              placeholder="Tu contraseña"
            />
          </label>

          {error && (
            <p role="alert" className="rounded-control bg-error-bg p-3 text-error">
              {error}
            </p>
          )}

          <Boton type="submit" anchoCompleto disabled={cargando}>
            {cargando ? 'Ingresando...' : 'Ingresar'}
          </Boton>
          <Boton variante="texto" onClick={() => navigate('/registro')}>
            ¿Tenés una invitación? Crear cuenta
          </Boton>
        </form>
      </Card>
    </FondoConfeti>
  )
}
