export const EVENTO_BIENVENIDA = 'colectaapp:mostrar-bienvenida'

/** Abre la bienvenida desde cualquier pantalla (por ejemplo, desde "¿Cómo funciona?"). */
export function mostrarBienvenida() {
  window.dispatchEvent(new Event(EVENTO_BIENVENIDA))
}
