/**
 * Validación de la fecha de nacimiento de un beneficiario (hijo/a en edad escolar).
 *
 * Misma regla que el backend (ParticipanteService.exigirFecha): ColectaApp es para
 * chicos de primaria y secundaria, de 6 a 18 años.
 * - Mínimo: que cumpla 6 en el año en curso (en marzo, primer grado tiene chicos de 5).
 * - Máximo: no más de 18 años.
 * El frontend avisa antes de enviar; el backend es el que decide.
 */
export const EDAD_MINIMA = 6
export const EDAD_MAXIMA = 18

const MENSAJE_EDAD = 'Tiene que ser un chico o chica de primaria o secundaria (de 6 a 18 años)'

/** Fecha local en formato YYYY-MM-DD (el que usan los <input type="date">). */
function aIso(fecha: Date): string {
  return fecha.toLocaleDateString('en-CA')
}

/** Último día válido: el 31/12 del año en que cumple 6. */
export function fechaMaximaNacimiento(): string {
  return `${new Date().getFullYear() - EDAD_MINIMA}-12-31`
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
  if (valor > aIso(new Date())) return 'La fecha de nacimiento no puede ser futura.'
  const minima = fechaMinimaNacimiento()
  const maxima = fechaMaximaNacimiento()
  if (valor < minima || valor > maxima) {
    return `${MENSAJE_EDAD}: la fecha va del ${aTexto(minima)} al ${aTexto(maxima)}.`
  }
  return null
}
