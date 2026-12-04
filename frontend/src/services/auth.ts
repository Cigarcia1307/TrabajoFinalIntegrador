
import type { UsuarioActual, Rol } from '../types/api'
import { USAR_MOCKS } from './config'
import { noEncontrado } from './errores'
import { api, guardarToken } from './http'
import { participantes, roles } from './mocks/datos'
import { idUsuarioMock } from './mocks/sesion'
import { responder } from './mocks/simular'

interface AuthResponse {
  token: string | null
  tipo: string
  email: string
  nombre: string
  apellido?: string
  rol: Rol
  /** Id del participante. Necesario para aportes y recaudador. */
  id?: string
  bienvenidaVista?: boolean
}

interface LoginRequest {
  email: string
  password: string
}

interface RegistroRequest {
  tokenInvitacion: string
  nombre: string
  apellido: string
  email: string
  password: string
  telefono?: string
  cbuAlias?: string
}

interface InvitacionRequest {
  email: string
}

interface InvitacionResponse {
  token: string
  email: string
  fechaExpiracion: string
  utilizada: boolean
}

export async function iniciarSesion(
  datos: LoginRequest,
): Promise<AuthResponse> {
  if (USAR_MOCKS) {
    throw new Error('Desactivá los mocks para iniciar sesión.')
  }

  const respuesta = await api.post<AuthResponse>(
    '/api/auth/login',
    datos,
  )

  if (!respuesta.token) {
    throw new Error('El servidor no devolvió un token JWT.')
  }

  guardarToken(respuesta.token)
  return respuesta
}

export async function registrarse(
  datos: RegistroRequest,
): Promise<AuthResponse> {
  if (USAR_MOCKS) {
    throw new Error('Desactivá los mocks para registrarte.')
  }

  const respuesta = await api.post<AuthResponse>(
    '/api/auth/registro',
    datos,
  )

  if (!respuesta.token) {
    throw new Error('El servidor no devolvió un token JWT.')
  }

  guardarToken(respuesta.token)
  return respuesta
}

export async function crearInvitacion(
  datos: InvitacionRequest,
): Promise<InvitacionResponse> {
  if (USAR_MOCKS) {
    throw new Error('Las invitaciones requieren el backend real.')
  }

  return api.post<InvitacionResponse>(
    '/api/auth/invitaciones',
    datos,
  )
}

/**
 * PATCH /api/auth/me/bienvenida — el tutorial de bienvenida ya se vio: no se muestra de nuevo,
 * en ningún navegador. En mocks se recuerda solo en este navegador (ver Bienvenida.tsx).
 */
export async function marcarBienvenidaVista(): Promise<void> {
  if (!USAR_MOCKS) await api.patch('/api/auth/me/bienvenida')
}

export function cerrarSesion(): void {
  guardarToken(null)
}

export async function obtenerUsuarioActual(): Promise<UsuarioActual> {
  if (!USAR_MOCKS) {
    const respuesta = await api.get<AuthResponse>('/api/auth/me')

    return {
      id: respuesta.id ?? respuesta.email,
      nombre: respuesta.nombre,
      apellido: respuesta.apellido ?? '',
      email: respuesta.email,
      rol: respuesta.rol,
      bienvenidaVista: respuesta.bienvenidaVista ?? false,
    }
  }

  const id = idUsuarioMock()
  const p = participantes.find((x) => x.id === id)

  if (!p) throw noEncontrado('Usuario')

  return responder({
    id: p.id,
    nombre: p.nombre,
    apellido: p.apellido,
    email: p.email,
    rol: roles[p.id] ?? 'PARTICIPANTE',
  })
}
