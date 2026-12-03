import { useEffect } from 'react'

/**
 * Aviso entre pantallas de que cambió un aporte de una colecta.
 *
 * En "Mis aportes" la misma colecta puede verse dos veces: en "Colectas que recaudás"
 * (el panel del recaudador) y en "Tus aportes" (la tarjeta propia, porque el recaudador
 * también aporta). Cada una carga sus datos por separado, así que cuando una registra
 * un cambio avisa, y todas las que muestran esa colecta vuelven a cargar.
 */
const EVENTO = 'colectaapp:aporte-cambiado'

export function avisarCambioAporte(colectaId: string) {
  window.dispatchEvent(new CustomEvent<string>(EVENTO, { detail: colectaId }))
}

/** Llama a `alCambiar` cada vez que cambia un aporte de `colectaId`. */
export function useCambiosAporte(colectaId: string, alCambiar: () => void) {
  useEffect(() => {
    const escuchar = (e: Event) => {
      if ((e as CustomEvent<string>).detail === colectaId) alCambiar()
    }
    window.addEventListener(EVENTO, escuchar)
    return () => window.removeEventListener(EVENTO, escuchar)
  }, [colectaId, alCambiar])
}
