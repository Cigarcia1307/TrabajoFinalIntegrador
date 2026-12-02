/**
 * Validación de la fecha de nacimiento de un beneficiario (hijo/a en edad escolar).
 *
 * Misma regla que el backend (ParticipanteService.exigirFecha): no puede ser
 * futura ni de hace más de EDAD_MAXIMA años. El frontend avisa antes de enviar;
 * el backend es el que decide.
 */
export const EDAD_MAXIMA = 18

/** Fecha local en formato YYYY-MM-DD (el que usan los <input type="date">). */
function aIso(fecha: Date): string {
  return fecha.toLocaleDateString('en-CA')
}

export function fechaMaximaNacimiento(): string {
  return aIso(new Date())
}

export function fechaMinimaNacimiento(): string {
  const hoy = new Date()
  return aIso(new Date(hoy.getFullYear() - EDAD_MAXIMA, hoy.getMonth(), hoy.getDate()))
}

function aTexto(iso: string): string {
  return iso.split('-').reverse().join('/')
}

/**
 * Devuelve el mensaje de error, o null si la fecha es válida.
 * `incompleta` es true cuando el navegador no pudo leer lo escrito
 * (por ejemplo 30/02): en ese caso el input entrega un valor vacío.
 */
export function validarFechaNacimiento(valor: string, incompleta = false): string | null {
  if (incompleta) return 'La fecha no es válida.'
  if (!valor) return 'Ingresá la fecha de nacimiento.'
  if (!/^\d{4}-\d{2}-\d{2}$/.test(valor)) return 'La fecha no es válida.'
  if (valor > fechaMaximaNacimiento()) return 'La fecha de nacimiento no puede ser futura.'
  const minima = fechaMinimaNacimiento()
  if (valor < minima) {
    return `La fecha no es válida: tiene que ser desde el ${aTexto(minima)} en adelante.`
  }
  return null
}
