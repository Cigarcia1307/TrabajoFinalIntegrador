
import { API_URL } from './config'
import { ErrorApi } from './errores'

const CLAVE_TOKEN = 'colectaapp.token'

export function guardarToken(token: string | null) {
  try {
    if (token) {
      localStorage.setItem(CLAVE_TOKEN, token)
    } else {
      localStorage.removeItem(CLAVE_TOKEN)
    }
  } catch {
    // Almacenamiento no disponible.
  }
}

export function obtenerToken(): string | null {
  try {
    return localStorage.getItem(CLAVE_TOKEN)
  } catch {
    return null
  }
}

/** Mensajes para la persona cuando el backend no manda un motivo propio. */
const MENSAJES_POR_ESTADO: Record<number, string> = {
  400: 'Hay datos que no son válidos. Revisalos y probá de nuevo.',
  403: 'No tenés permiso para hacer esto.',
  404: 'No encontramos lo que buscabas.',
  409: 'No se pudo hacer porque entra en conflicto con otro dato.',
}

/**
 * Convierte la respuesta de error en un texto legible. Spring responde un JSON
 * ({ status, error, message, path }): se usa su `message` si trae uno; si no,
 * un mensaje según el código. Nunca se muestra el JSON crudo.
 */
function mensajeDeError(status: number, texto: string): string {
  try {
    const cuerpo = JSON.parse(texto) as { message?: unknown }
    if (typeof cuerpo.message === 'string' && cuerpo.message.trim()) return cuerpo.message
  } catch {
    // No era JSON: puede ser un texto plano útil.
    if (texto && texto.length < 200 && !texto.trimStart().startsWith('<')) return texto
  }
  if (status >= 500) return 'Algo falló en el servidor. Probá de nuevo en un rato.'
  return MENSAJES_POR_ESTADO[status] ?? 'No se pudo completar la acción. Probá de nuevo.'
}

async function pedir<T>(
  metodo: string,
  ruta: string,
  cuerpo?: unknown,
): Promise<T> {
  const token = obtenerToken()

  const respuesta = await fetch(`${API_URL}${ruta}`, {
    method: metodo,
    headers: {
      'Content-Type': 'application/json',
      ...(token ? { Authorization: `Bearer ${token}` } : {}),
    },
    body: cuerpo === undefined ? undefined : JSON.stringify(cuerpo),
  })

  if (
      respuesta.status === 401 &&
      ruta !== '/api/auth/login' &&
      ruta !== '/api/auth/registro'
  ) {
    guardarToken(null)
    window.location.href = '/login'
    throw new ErrorApi(401, 'Sesión expirada. Iniciá sesión nuevamente.')
  }

  if (!respuesta.ok) {
    const texto = await respuesta.text().catch(() => '')
    throw new ErrorApi(respuesta.status, mensajeDeError(respuesta.status, texto))
  }

  if (respuesta.status === 204) {
    return undefined as T
  }

  const tipo = respuesta.headers.get('content-type') ?? ''

  return (
    tipo.includes('application/json')
      ? respuesta.json()
      : respuesta.text()
  ) as Promise<T>
}

export const api = {
  get: <T>(ruta: string) => pedir<T>('GET', ruta),
  post: <T>(ruta: string, cuerpo?: unknown) =>
    pedir<T>('POST', ruta, cuerpo),
  put: <T>(ruta: string, cuerpo?: unknown) =>
    pedir<T>('PUT', ruta, cuerpo),
  patch: <T>(ruta: string, cuerpo?: unknown) =>
    pedir<T>('PATCH', ruta, cuerpo),
  delete: <T>(ruta: string) => pedir<T>('DELETE', ruta),
}
