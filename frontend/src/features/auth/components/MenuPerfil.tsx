import { useEffect, useRef, useState } from 'react'
import { useNavigate } from 'react-router'
import { cerrarSesion } from '../../../services/auth'

interface MenuPerfilProps {
  nombre: string
  apellido?: string
}

export function MenuPerfil({
  nombre,
  apellido,
}: MenuPerfilProps) {
  const navigate = useNavigate()
  const [abierto, setAbierto] = useState(false)
  const menuRef = useRef<HTMLDivElement>(null)

  // Cerrar el menú al presionar fuera o pulsar Escape.
  useEffect(() => {
    if (!abierto) return

    function cerrarFuera(evento: MouseEvent) {
      if (
        menuRef.current &&
        !menuRef.current.contains(evento.target as Node)
      ) {
        setAbierto(false)
      }
    }

    function cerrarConEscape(evento: KeyboardEvent) {
      if (evento.key === 'Escape') {
        setAbierto(false)
      }
    }

    document.addEventListener('mousedown', cerrarFuera)
    document.addEventListener('keydown', cerrarConEscape)

    return () => {
      document.removeEventListener('mousedown', cerrarFuera)
      document.removeEventListener('keydown', cerrarConEscape)
    }
  }, [abierto])

  function salir() {
    cerrarSesion()
    setAbierto(false)
    navigate('/', { replace: true })
  }

  const opciones = [
    {
      nombre: 'Mis datos personales',
      color: 'bg-confeti-lila',
      ruta: '/mi-cuenta',
      icono: 'usuario',
    },
    {
      nombre: 'Mis hijos',
      color: 'bg-confeti-mostaza',
      ruta: '/mi-cuenta/hijos',
      icono: 'cumpleanos',
    },
    {
      nombre: 'Mis datos de cobro',
      color: 'bg-confeti-turquesa',
      ruta: '/mi-cuenta/cobro',
      icono: 'cobro',
    },
  ]

  return (
    <div ref={menuRef} className="relative z-30">

      {/* Botón del perfil */}
      <button
        type="button"
        aria-label="Abrir menú personal"
        aria-expanded={abierto}
        aria-controls="menu-perfil"
        onClick={() => setAbierto((valor) => !valor)}
        className="flex h-12 w-12 shrink-0 items-center justify-center rounded-full bg-confeti-lila text-tinta shadow-sutil transition-transform hover:scale-105"
      >
        <svg
          aria-hidden="true"
          viewBox="0 0 24 24"
          className="h-6 w-6"
          fill="none"
          stroke="currentColor"
          strokeWidth="1.8"
          strokeLinecap="round"
        >
          <circle cx="12" cy="7" r="4" />
          <path d="M4 21v-2a8 8 0 0 1 16 0v2" />
        </svg>
      </button>

      {/* Menú desplegable */}
      {abierto && (
        <div
          id="menu-perfil"
          className="absolute right-0 top-full mt-3 flex w-72 max-w-[calc(100vw-2.5rem)] flex-col gap-2 rounded-card border border-borde bg-superficie p-3 shadow-elevado"
        >

          {/* Identidad del usuario */}
          <div className="relative overflow-hidden rounded-control bg-confeti-lila p-4">

            <span
              aria-hidden="true"
              className="absolute -right-4 -top-5 h-16 w-16 rounded-full bg-confeti-mostaza"
            />

            <span
              aria-hidden="true"
              className="absolute bottom-2 right-5 h-4 w-4 rounded-full bg-confeti-coral"
            />

            <div className="relative pr-8">

              <p className="break-words text-lead font-extrabold text-tinta">
                {nombre} {apellido}
              </p>

              <p className="text-caption text-tinta">
                Mi cuenta personal
              </p>

            </div>

          </div>

          {/* Opciones personales */}
          {opciones.map((opcion) => (
            <button
              key={opcion.ruta}
              type="button"
              onClick={() => {
                setAbierto(false)
                navigate(opcion.ruta)
              }}
              className="flex w-full items-center gap-3 rounded-control p-2 text-left text-tinta transition-colors hover:bg-crema"
            >

              <span
                className={`flex h-10 w-10 shrink-0 items-center justify-center rounded-control ${opcion.color}`}
              >
                <svg
                  aria-hidden="true"
                  viewBox="0 0 24 24"
                  className="h-5 w-5"
                  fill="none"
                  stroke="currentColor"
                  strokeWidth="1.8"
                  strokeLinecap="round"
                  strokeLinejoin="round"
                >
                  {opcion.icono === 'usuario' && (
                    <>
                      <circle cx="12" cy="7" r="4" />
                      <path d="M4 21v-2a8 8 0 0 1 16 0v2" />
                    </>
                  )}

                  {opcion.icono === 'cumpleanos' && (
                    <>
                      <path d="M4 13h16v8H4z" />
                      <path d="M8 13V9M12 13V9M16 13V9" />
                      <path d="M8 6V5M12 6V5M16 6V5" />
                      <path d="M4 17h16" />
                    </>
                  )}

                  {opcion.icono === 'cobro' && (
                    <>
                      <rect x="3" y="5" width="18" height="15" rx="3" />
                      <path d="M16 11h5v5h-5a2.5 2.5 0 0 1 0-5Z" />
                    </>
                  )}
                </svg>
              </span>

              <span className="font-bold">
                {opcion.nombre}
              </span>

            </button>
          ))}

          <div className="my-1 border-t border-borde" />

          {/* Cerrar sesión */}
          <button
            type="button"
            onClick={salir}
            className="flex w-full items-center gap-3 rounded-control p-2 text-left font-bold text-error transition-colors hover:bg-error-bg"
          >

            <span className="flex h-10 w-10 shrink-0 items-center justify-center rounded-control bg-error-bg">

              <svg
                aria-hidden="true"
                viewBox="0 0 24 24"
                className="h-5 w-5"
                fill="none"
                stroke="currentColor"
                strokeWidth="1.8"
                strokeLinecap="round"
                strokeLinejoin="round"
              >
                <path d="M10 17l5-5-5-5M15 12H3" />
                <path d="M14 3h5a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2h-5" />
              </svg>

            </span>

            Cerrar sesión

          </button>

        </div>
      )}

    </div>
  )
}