/** Error de la API con su código HTTP. */
export class ErrorApi extends Error {
  readonly status: number

  constructor(status: number, mensaje: string) {
    super(mensaje)
    this.name = 'ErrorApi'
    this.status = status
  }
}

export const noEncontrado = (que: string) =>
  new ErrorApi(404, `${que} no encontrado`)

export const prohibido = (motivo: string) =>
  new ErrorApi(403, motivo)

// Convierte las respuestas de la API en mensajes amigables.
export function mensajeErrorApi(
  status: number,
  respuesta: string,
  ruta: string,
): string {

  if (status === 401 && ruta === '/api/auth/login') {
    return 'El correo o la contraseña son incorrectos. Si todavía no tenés una cuenta, podés registrarte.'
  }

  if (status === 409 && ruta === '/api/auth/registro') {
    return 'Ya existe una cuenta con ese correo. Podés iniciar sesión.'
  }

  if (status >= 500) {
    return 'Ocurrió un problema en el servidor. Intentá nuevamente en unos minutos.'
  }

  try {
    const datos = JSON.parse(respuesta)

    if (typeof datos.message === 'string' && datos.message.trim()) {
      return datos.message
    }

    if (typeof datos.detail === 'string' && datos.detail.trim()) {
      return datos.detail
    }
  } catch {
    // La respuesta puede ser texto en lugar de JSON.
  }

  switch (status) {
    case 400:
      return 'Revisá los datos ingresados.'

    case 401:
      return 'Tu sesión ha expirado. Volvé a iniciar sesión.'

    case 403:
      return 'No tenés permisos para realizar esta acción.'

    case 404:
      return 'No encontramos lo que estás buscando.'

    case 409:
      return 'No se pudo completar la operación debido a un conflicto.'

    case 410:
      return 'El recurso ya no está disponible o ha vencido.'

    case 422:
      return 'Revisá los datos ingresados.'

    default:
      return 'No pudimos completar la operación. Intentá nuevamente.'
  }
}