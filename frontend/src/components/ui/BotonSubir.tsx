import { useEffect, useState } from 'react'
import { ChevronUp } from 'lucide-react'

/** A partir de cuántos píxeles de scroll aparece el botón. */
const UMBRAL = 400

/**
 * Botón flotante para volver al principio de la pantalla.
 * Aparece solo cuando la página ya bajó un poco; en el celular se ubica
 * arriba de la barra de navegación inferior.
 */
export function BotonSubir() {
  const [visible, setVisible] = useState(false)

  useEffect(() => {
    function revisar() {
      setVisible(window.scrollY > UMBRAL)
    }
    revisar()
    window.addEventListener('scroll', revisar, { passive: true })
    return () => window.removeEventListener('scroll', revisar)
  }, [])

  function subir() {
    const sinAnimacion = window.matchMedia('(prefers-reduced-motion: reduce)').matches
    window.scrollTo({ top: 0, behavior: sinAnimacion ? 'auto' : 'smooth' })
  }

  return (
    <button
      type="button"
      onClick={subir}
      aria-label="Volver arriba"
      title="Volver arriba"
      tabIndex={visible ? 0 : -1}
      aria-hidden={!visible}
      className={`fixed bottom-28 right-5 z-20 flex size-12 items-center justify-center rounded-full border border-tinta/15 bg-superficie/60 text-tinta shadow-elevado backdrop-blur-md transition-all duration-200 hover:bg-superficie/90 md:bottom-8 md:right-8 ${
        visible ? 'opacity-100' : 'pointer-events-none translate-y-3 opacity-0'
      }`}
    >
      <ChevronUp size={26} strokeWidth={2.5} aria-hidden />
    </button>
  )
}
