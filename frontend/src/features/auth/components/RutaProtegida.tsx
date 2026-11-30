import { Navigate, Outlet, useLocation } from 'react-router'
import { useEffect, useState } from 'react'
import { obtenerUsuarioActual } from '../../../services/auth'
import { LogoRueda } from '../../../components/marca/LogoRueda'

export function RutaProtegida() {
  const location = useLocation()

  const [estado, setEstado] = useState<
    'cargando' | 'autenticado' | 'no-autenticado'
  >('cargando')

  useEffect(() => {
    let vigente = true

    obtenerUsuarioActual()
      .then(() => {
        if (vigente) setEstado('autenticado')
      })
      .catch(() => {
        if (vigente) setEstado('no-autenticado')
      })

    return () => {
      vigente = false
    }
  }, [])

  if (estado === 'cargando') {
    return (
      <main className="flex min-h-dvh flex-col items-center justify-center gap-6 bg-crema px-5">

        <LogoRueda />

        <div
          aria-hidden="true"
          className="h-10 w-10 animate-spin rounded-full border-4 border-borde border-t-tinta"
        />

        <p
          role="status"
          className="text-body font-semibold text-texto-suave"
        >
          Verificando sesión...
        </p>

      </main>
    )
  }

  if (estado === 'no-autenticado') {
    const destino =
      location.pathname === '/crear-grupo'
        ? 'crear'
        : location.pathname === '/ingresar-grupo'
          ? 'ingresar'
          : null

    return (
      <Navigate
        to={destino ? `/login?destino=${destino}` : '/login'}
        replace
      />
    )
  }

  return <Outlet />
}