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

type Seccion = {
  a: string
  etiqueta: string
  Icono: LucideIcon
  color: string
  fondo: string
  borde: string
}

const seccionesBase: Seccion[] = [
  {
    a: '/',
    etiqueta: 'Inicio',
    Icono: House,
    color: '#FFE5A5',
    fondo: '#FFF0CE',
    borde: '#EFD99F',
  },
  {
    a: '/colectas',
    etiqueta: 'Colectas',
    Icono: CalendarDays,
    color: '#F9CEBB',
    fondo: '#FCE5D9',
    borde: '#EEC5B2',
  },
  {
    a: '/aportes',
    etiqueta: 'Aportes',
    Icono: Wallet,
    color: '#BCE7DE',
    fondo: '#E1F3ED',
    borde: '#B6DDD3',
  },
  {
    a: '/grupo',
    etiqueta: 'Grupo',
    Icono: Users,
    color: '#D9C9F5',
    fondo: '#EEE5FA',
    borde: '#D5C3EF',
  },
  {
    a: '/indice',
    etiqueta: 'Índice',
    Icono: Scale,
    color: '#C4E0F5',
    fondo: '#E5F0FA',
    borde: '#BBD7EC',
  },
  {
    a: '/perfil',
    etiqueta: 'Perfil',
    Icono: UserRound,
    color: '#F3D1C8',
    fondo: '#F9E6DF',
    borde: '#EAC9BF',
  },
]

const seccionesOrganizadora: Seccion[] = [
  ...seccionesBase.slice(0, 2),
  {
    a: '/rueda',
    etiqueta: 'Rueda',
    Icono: FerrisWheel,
    color: '#F6DDA6',
    fondo: '#FFF0D5',
    borde: '#EBD29B',
  },
  ...seccionesBase.slice(2),
]

export function AppLayout() {
  const navigate = useNavigate()
  const [esOrganizadora, setEsOrganizadora] = useState(false)

  useEffect(() => {
    obtenerUsuarioActual()
        .then((u) => setEsOrganizadora(u.rol === 'ADMINISTRADOR'))
        .catch(() => undefined)
  }, [])

  const secciones = esOrganizadora
      ? seccionesOrganizadora
      : seccionesBase

  function salir() {
    cerrarSesion()
    navigate('/login', { replace: true })
  }

  return (
      <div className="min-h-dvh bg-[#FFFBF6] md:grid md:grid-cols-[18rem_minmax(0,1fr)]">

        {/* Menú lateral de escritorio */}
        <aside className="hidden md:sticky md:top-5 md:my-5 md:ml-5 md:flex md:h-[calc(100dvh-2.5rem)] md:flex-col md:gap-6 md:overflow-y-auto rounded-[30px] border-2 border-[#E8D8C8] bg-[#FFF3E8] px-5 py-6 shadow-[0_8px_25px_rgba(90,65,40,0.09)]">

          <div className="border-b border-[#E5D5C5] px-1 pb-5">
            <LogoRueda />
          </div>

          <nav aria-label="Principal" className="flex flex-col gap-2">
            {secciones.map(({ a, etiqueta, Icono, color, fondo, borde }) => (
                <NavLink
                    key={a}
                    to={a}
                    end={a === '/'}
                    className={({ isActive }) =>
                        `flex min-h-14 items-center gap-3 rounded-2xl border px-3 font-semibold text-tinta transition-colors ${
                            isActive
                                ? 'font-extrabold'
                                : 'hover:bg-white/60'
                        }`
                    }
                    style={({ isActive }) => ({
                      backgroundColor: isActive ? fondo : undefined,
                      borderColor: isActive ? borde : 'transparent',
                    })}
                >
              <span
                  className="flex h-10 w-10 shrink-0 items-center justify-center rounded-full"
                  style={{ backgroundColor: color }}
              >
                <Icono size={20} aria-hidden />
              </span>

                  {etiqueta}
                </NavLink>
            ))}
          </nav>

          {/* Ayuda y cierre de sesión */}
          <div className="mt-auto flex flex-col gap-2 border-t border-[#E5D5C5] pt-4">

            <NavLink
                to="/como-funciona"
                className={({ isActive }) =>
                    `flex min-h-12 items-center gap-3 rounded-2xl px-3 text-sm font-semibold text-tinta ${
                        isActive
                            ? 'bg-[#F3E5D5]'
                            : 'hover:bg-white/60'
                    }`
                }
            >
            <span className="flex h-9 w-9 shrink-0 items-center justify-center rounded-full bg-[#F5E6D5]">
              <CircleHelp size={19} aria-hidden />
            </span>
              ¿Cómo funciona?
            </NavLink>

            <button
                type="button"
                onClick={salir}
                className="flex min-h-12 items-center gap-3 rounded-2xl border border-[#E5D5C5] px-3 text-sm font-semibold text-tinta transition-colors hover:bg-white/60"
            >
            <span className="flex h-9 w-9 shrink-0 items-center justify-center rounded-full bg-[#F3D1C8]">
              <LogOut size={19} aria-hidden />
            </span>
              Cerrar sesión
            </button>
          </div>
        </aside>

        {/* Contenido principal */}
        <div className="flex min-h-dvh flex-col">

          {/* Encabezado para celulares */}
          <header className="flex items-center justify-between px-5 pb-2 pt-5 md:hidden">
            <LogoRueda />

            <div className="flex items-center gap-2">
              <NavLink
                  to="/como-funciona"
                  aria-label="¿Cómo funciona?"
                  title="¿Cómo funciona?"
                  className={({ isActive }) =>
                      `flex min-h-11 min-w-11 items-center justify-center rounded-full text-tinta ${
                          isActive
                              ? 'bg-[#E5D5C5]'
                              : 'bg-[#F5E6D5]'
                      }`
                  }
              >
                <CircleHelp size={22} aria-hidden />
              </NavLink>

              <button
                  type="button"
                  onClick={salir}
                  aria-label="Cerrar sesión"
                  title="Cerrar sesión"
                  className="flex min-h-11 min-w-11 items-center justify-center rounded-full bg-[#F3D1C8] text-tinta"
              >
                <LogOut size={22} aria-hidden />
              </button>
            </div>
          </header>

          <main className="mx-auto w-full max-w-6xl flex-1 px-5 pb-28 pt-4 md:px-8 md:pb-12 md:pt-10">
            <Outlet />
          </main>

          <BotonSubir />
          <Bienvenida />

          {/* Menú inferior para celulares */}
          <nav
              aria-label="Principal"
              className={`fixed inset-x-0 bottom-0 grid ${
                  esOrganizadora ? 'grid-cols-7' : 'grid-cols-6'
              } border-t border-[#E5D5C5] bg-[#FFF6ED] px-1 pb-4 pt-2 md:hidden`}
          >
            {secciones.map(({ a, etiqueta, Icono, color, fondo }) => (
                <NavLink
                    key={a}
                    to={a}
                    end={a === '/'}
                    className={({ isActive }) =>
                        `flex min-h-12 min-w-0 flex-col items-center justify-center gap-1 text-caption max-[374px]:text-[0.6875rem] max-[374px]:tracking-tight ${
                            isActive
                                ? 'font-extrabold text-tinta'
                                : 'font-semibold text-texto-suave'
                        }`
                    }
                >
                  {({ isActive }) => (
                      <>
                  <span
                      className="flex h-9 w-9 items-center justify-center rounded-full"
                      style={{
                        backgroundColor: isActive ? color : fondo,
                      }}
                  >
                    <Icono size={20} aria-hidden />
                  </span>
                        {etiqueta}
                      </>
                  )}
                </NavLink>
            ))}
          </nav>
        </div>
      </div>
  )
}