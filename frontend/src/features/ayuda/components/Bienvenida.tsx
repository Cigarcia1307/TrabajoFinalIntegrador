import { useEffect, useRef, useState } from 'react'
import './Bienvenida.css'
import { Link } from 'react-router'
import { X } from 'lucide-react'
import { Boton } from '../../../components/ui'
import { marcarBienvenidaVista, obtenerUsuarioActual } from '../../../services'
import { ANIO, IDEA, IDEA_EN_UNA_FRASE, PARA_QUIEN_CORTO, ROLES } from '../contenido'
import { DibujoRueda } from './DibujoRueda'
import { Chip } from './piezas'
import { FONDO, ICONO_IDEA, ICONO_ROL } from '../estilos'
import { EVENTO_BIENVENIDA } from '../bienvenida'

/**
 * Bienvenida del primer ingreso: 4 pantallas cortas con la idea, los roles y el año.
 * Se muestra una sola vez por persona: se guarda en su cuenta (vale en cualquier navegador o
 * computadora) y, como respaldo, en este navegador. Se puede saltar en cualquier momento y
 * se vuelve a ver desde "¿Cómo funciona?".
 */

const clave = (usuarioId: string) => `colectaapp.bienvenidaVista.${usuarioId}`

function yaLaVio(usuarioId: string): boolean {
  try {
    return localStorage.getItem(clave(usuarioId)) !== null
  } catch {
    return true // sin almacenamiento, no insistimos en cada ingreso
  }
}

function marcarVista(usuarioId: string) {
  try {
    localStorage.setItem(clave(usuarioId), new Date().toISOString())
  } catch {
    // Almacenamiento no disponible: no pasa nada.
  }
}

const PANTALLAS = ['Bienvenida', 'La idea', 'Quién hace qué', 'Tu año'] as const

export function Bienvenida() {
  const dialogo = useRef<HTMLDialogElement>(null)
  const [usuarioId, setUsuarioId] = useState<string | null>(null)
  const [pantalla, setPantalla] = useState(0)

  function abrir() {
    setPantalla(0)
    if (!dialogo.current?.open) dialogo.current?.showModal()
    // El foco arranca en el botón principal ("Siguiente"), no en "Saltar".
    requestAnimationFrame(() =>
      dialogo.current?.querySelector<HTMLElement>('[data-principal]')?.focus({ preventScroll: true }),
    )
  }

  /** Cierra con un fundido corto antes de quitar el diálogo. */
  function cerrar() {
    const d = dialogo.current
    if (!d?.open || d.classList.contains('cerrando')) return
    const sinMovimiento = window.matchMedia('(prefers-reduced-motion: reduce)').matches
    d.classList.add('cerrando')
    window.setTimeout(() => {
      d.classList.remove('cerrando')
      d.close()
    }, sinMovimiento ? 150 : 300)
  }

  useEffect(() => {
    let vigente = true
    obtenerUsuarioActual()
      .then((usuario) => {
        if (!vigente) return
        setUsuarioId(usuario.id)
        if (usuario.bienvenidaVista) return
        if (yaLaVio(usuario.id)) {
          // La vio antes de que se guardara en la cuenta: se anota ahí, sin volver a mostrarla.
          marcarBienvenidaVista().catch(() => undefined)
          return
        }
        abrir()
      })
      .catch(() => undefined)

    window.addEventListener(EVENTO_BIENVENIDA, abrir)
    return () => {
      vigente = false
      window.removeEventListener(EVENTO_BIENVENIDA, abrir)
    }
  }, [])

  const ultima = pantalla === PANTALLAS.length - 1

  return (
    <dialog
      ref={dialogo}
      aria-labelledby="titulo-bienvenida"
      onClose={() => {
        if (!usuarioId) return
        marcarVista(usuarioId)
        marcarBienvenidaVista().catch(() => undefined)
      }}
      onCancel={(e) => {
        // Escape: cerrar con la misma animación que "Saltar".
        e.preventDefault()
        cerrar()
      }}
      className="bienvenida fixed inset-0 m-auto h-fit max-h-[calc(100dvh-2rem)] w-[calc(100%-2rem)] max-w-md overflow-hidden rounded-card bg-superficie p-0 text-tinta shadow-elevado backdrop:bg-tinta/50"
    >
      <div className="flex max-h-[calc(100dvh-2rem)] flex-col">
        <div className="flex items-center justify-between gap-3 px-6 pt-5">
          <p className="text-caption font-bold tracking-wider text-texto-suave uppercase">
            Tutorial rápido · {pantalla + 1} de {PANTALLAS.length}
          </p>
          <button
            type="button"
            onClick={cerrar}
            className="flex min-h-11 items-center gap-1 rounded-full px-3 text-body font-bold text-tinta hover:bg-tinta/5"
          >
            Saltar
            <X size={18} aria-hidden />
          </button>
        </div>

        <div key={pantalla} className="bienvenida-pantalla min-h-0 flex-1 overflow-y-auto px-6 pt-3 pb-2">
          {pantalla === 0 && (
            <div className="flex flex-col items-center gap-3 text-center">
              <div className="flex flex-col gap-1">
                <h2 id="titulo-bienvenida" className="text-h2 font-extrabold">
                  ¡Te damos la bienvenida a ColectaApp!
                </h2>
                <p className="text-body font-bold text-texto-suave">4 pasos, menos de un minuto.</p>
              </div>
              <p className="rounded-full bg-confeti-cielo/30 px-4 py-1.5 text-caption font-bold">{PARA_QUIEN_CORTO}</p>
              <DibujoRueda className="w-full max-w-48" />
              <p className="text-caption text-texto-suave">{IDEA_EN_UNA_FRASE}</p>
            </div>
          )}

          {pantalla === 1 && (
            <div className="flex flex-col gap-4">
              <h2 id="titulo-bienvenida" className="text-h2 font-extrabold">La idea</h2>
              {IDEA.map((punto, i) => (
                <div key={punto.titulo} className="flex gap-3">
                  <Chip icono={ICONO_IDEA[i]} color={punto.color} />
                  <div>
                    <h3 className="font-extrabold">{punto.titulo}</h3>
                    <p className="text-caption text-texto-suave">{punto.texto}</p>
                  </div>
                </div>
              ))}
            </div>
          )}

          {pantalla === 2 && (
            <div className="flex flex-col gap-4">
              <div>
                <h2 id="titulo-bienvenida" className="text-h2 font-extrabold">Quién hace qué</h2>
                <p className="text-caption text-texto-suave">Todas las personas son una familia. Además, te puede tocar:</p>
              </div>
              {ROLES.map((rol) => (
                <div key={rol.id} className="flex gap-3">
                  <Chip icono={ICONO_ROL[rol.id]} color={rol.color} />
                  <div>
                    <h3 className="font-extrabold">{rol.nombre}</h3>
                    <p className="text-caption text-texto-suave">{rol.quien}</p>
                  </div>
                </div>
              ))}
            </div>
          )}

          {pantalla === 3 && (
            <div className="flex flex-col gap-4">
              <h2 id="titulo-bienvenida" className="text-h2 font-extrabold">Tu año</h2>
              <ol className="flex flex-col gap-3">
                {ANIO.map((momento, i) => (
                  <li key={momento.titulo} className="flex gap-3">
                    <span
                      className={`flex size-9 shrink-0 items-center justify-center rounded-full font-extrabold ${FONDO[momento.color]}`}
                    >
                      {i + 1}
                    </span>
                    <div>
                      <h3 className="font-extrabold">
                        {momento.cuando}: {momento.titulo.toLowerCase()}
                      </h3>
                      <p className="text-caption text-texto-suave">{momento.texto}</p>
                    </div>
                  </li>
                ))}
              </ol>
              <Link to="/como-funciona" onClick={cerrar} className="text-body font-bold underline underline-offset-4">
                Ver el manual completo
              </Link>
            </div>
          )}
        </div>

        <div className="flex items-center justify-between gap-3 border-t border-borde px-6 py-4 max-[359px]:justify-end max-[359px]:px-4">
          <div className="flex gap-1.5 max-[359px]:hidden" aria-hidden>
            {PANTALLAS.map((nombre, i) => (
              <span key={nombre} className={`h-2 rounded-full transition-all ${i === pantalla ? 'w-6 bg-tinta' : 'w-2 bg-borde'}`} />
            ))}
          </div>
          <div className="flex gap-2">
            {pantalla > 0 && (
              <Boton variante="texto" onClick={() => setPantalla(pantalla - 1)}>
                Atrás
              </Boton>
            )}
            <Boton data-principal onClick={() => (ultima ? cerrar() : setPantalla(pantalla + 1))}>
              {ultima ? 'Empezar' : 'Siguiente'}
            </Boton>
          </div>
        </div>
      </div>
    </dialog>
  )
}
