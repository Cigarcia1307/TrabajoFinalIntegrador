
import {
  CalendarDays,
  CircleHelp,
  FerrisWheel,
  House,
  LogOut,
  Scale,
  UserRound,
  Users,
  Wallet,
  type LucideIcon,
} from 'lucide-react'
import { useEffect, useState } from 'react'
import { NavLink, Outlet, useNavigate } from 'react-router'
import { cerrarSesion, obtenerUsuarioActual } from '../services/auth'
import { LogoRueda } from '../components/marca/LogoRueda'
import { BotonSubir } from '../components/ui'
import { Bienvenida } from '../features/ayuda/components/Bienvenida'

type Seccion = { a: string; etiqueta: string; Icono: LucideIcon }

const seccionesBase: Seccion[] = [
  { a: '/', etiqueta: 'Inicio', Icono: House },
  { a: '/colectas', etiqueta: 'Colectas', Icono: CalendarDays },
  { a: '/aportes', etiqueta: 'Aportes', Icono: Wallet },
  { a: '/grupo', etiqueta: 'Grupo', Icono: Users },
  { a: '/indice', etiqueta: 'Índice', Icono: Scale },
  { a: '/perfil', etiqueta: 'Perfil', Icono: UserRound },
]

/** La organizadora suma "Rueda" (armar y consultar la rueda del año), después de Colectas. */
const seccionesOrganizadora: Seccion[] = [
  ...seccionesBase.slice(0, 2),
  { a: '/rueda', etiqueta: 'Rueda', Icono: FerrisWheel },
  ...seccionesBase.slice(2),
]

/**
 * Estructura común a todas las pantallas con sesión iniciada.
 * Mobile: encabezado arriba + navegación fija abajo.
 * Escritorio (md: 768px+): barra lateral a la izquierda.
 */
export function AppLayout() {
  const navigate = useNavigate()
  const [esOrganizadora, setEsOrganizadora] = useState(false)

  useEffect(() => {
    obtenerUsuarioActual()
      .then((u) => setEsOrganizadora(u.rol === 'ADMINISTRADOR'))
      .catch(() => undefined)
  }, [])

  const secciones = esOrganizadora ? seccionesOrganizadora : seccionesBase

  function salir() {
    cerrarSesion()
    navigate('/login', { replace: true })
  }

  return (
      <div className="min-h-dvh md:grid md:grid-cols-[15rem_minmax(0,1fr)]">
        <aside className="hidden border-r border-borde bg-superficie px-5 py-7 md:sticky md:top-0 md:flex md:h-dvh md:flex-col md:gap-8 md:overflow-y-auto">
          <LogoRueda />

          <nav aria-label="Principal" className="flex flex-col gap-1">
            {secciones.map(({ a, etiqueta, Icono }) => (
                <NavLink
                    key={a}
                    to={a}
                    end={a === '/'}
                    className={({ isActive }) =>
                        `flex min-h-11 items-center gap-3 rounded-full px-4 font-semibold ${
                            isActive
                                ? 'bg-tinta text-white'
                                : 'text-tinta hover:bg-tinta/5'
                        }`
                    }
                >
                  <Icono size={20} aria-hidden />
                  {etiqueta}
                </NavLink>
            ))}
          </nav>

          {/* Ayuda y cierre de sesión, abajo de la barra: siempre a la vista */}
          <div className="mt-auto flex flex-col gap-2">
          <NavLink
              to="/como-funciona"
              className={({ isActive }) =>
                  `flex min-h-11 items-center gap-3 rounded-full px-4 font-semibold ${
                      isActive ? 'bg-tinta text-white' : 'text-tinta hover:bg-tinta/5'
                  }`
              }
          >
            <CircleHelp size={20} aria-hidden />
            ¿Cómo funciona?
          </NavLink>
          <button
              type="button"
              onClick={salir}
              className="flex min-h-11 items-center gap-3 rounded-full border border-borde px-4 font-semibold text-tinta hover:bg-tinta/5"
          >
            <LogOut size={20} aria-hidden />
            Cerrar sesión
          </button>
          </div>
        </aside>

        <div className="flex min-h-dvh flex-col">
          <header className="flex items-center justify-between px-5 pt-5 pb-2 md:hidden">
            <LogoRueda />

            <div className="flex items-center gap-1">
            {/* Ayuda en celular */}
            <NavLink
                to="/como-funciona"
                aria-label="¿Cómo funciona?"
                title="¿Cómo funciona?"
                className={({ isActive }) =>
                    `flex min-h-11 min-w-11 items-center justify-center rounded-full ${
                        isActive ? 'bg-tinta text-white' : 'text-tinta hover:bg-tinta/5'
                    }`
                }
            >
              <CircleHelp size={22} aria-hidden />
            </NavLink>

            {/* Cerrar sesión en celular */}
            <button
                type="button"
                onClick={salir}
                aria-label="Cerrar sesión"
                title="Cerrar sesión"
                className="flex min-h-11 min-w-11 items-center justify-center rounded-full text-tinta hover:bg-tinta/5"
            >
              <LogOut size={22} aria-hidden />
            </button>
            </div>
          </header>

          <main className="mx-auto w-full max-w-5xl flex-1 px-5 pb-28 pt-4 md:px-12 md:pb-12 md:pt-10">
            <Outlet />
          </main>

          <BotonSubir />
          <Bienvenida />

          <nav
              aria-label="Principal"
              className={`fixed inset-x-0 bottom-0 grid ${esOrganizadora ? 'grid-cols-7' : 'grid-cols-6'} border-t border-borde bg-superficie px-1 pb-4 pt-2 md:hidden`}
          >
            {secciones.map(({ a, etiqueta, Icono }) => (
                <NavLink
                    key={a}
                    to={a}
                    end={a === '/'}
                    className={({ isActive }) =>
                        `flex min-h-12 min-w-0 flex-col items-center justify-center gap-0.5 text-caption max-[374px]:text-[0.6875rem] max-[374px]:tracking-tight ${
                            isActive
                                ? 'font-extrabold text-tinta'
                                : 'font-semibold text-texto-suave'
                        }`
                    }
                >
                  <Icono size={22} aria-hidden />
                  {etiqueta}
                </NavLink>
            ))}
          </nav>
        </div>
      </div>
  )
}
