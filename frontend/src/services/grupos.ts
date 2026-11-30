import { api } from './http'

// Índices disponibles para la votación.
export type IndiceGrupo =
  | 'nafta_ypf'
  | 'dolar_mep'
  | 'cajita_feliz'

export interface Grupo {
  id: string
  nombre: string
  creadoPor: string
  fechaCreacion: string
  activo: boolean
}

export interface CicloLectivoGrupo {
  id: string
  grupoId: string
  fechaInicio: string
  fechaFin: string
  anio: number
  activo: boolean
}

export interface OpcionVotacionGrupo {
  indice: IndiceGrupo
  cantidadUnidades: number
}

export interface ResultadoOpcionGrupo
  extends OpcionVotacionGrupo {
  votos: number
}

export interface VotacionGrupo {
  id: string
  grupoId: string
  cicloLectivoId: string
  estado: string
  fechaApertura: string
  fechaVencimiento: string
  fechaCierre: string | null
  opciones: ResultadoOpcionGrupo[]
  miVoto: IndiceGrupo | null
  cantidadVotaron: number
  cantidadParticipantes: number
  indiceElegido: IndiceGrupo | null
  cantidadUnidades: number | null
  puedeVotar: boolean
  puedeDesempatar: boolean
}

export interface InvitacionGrupo {
  grupoId: string
  codigo: string
  fechaCreacion: string
  fechaExpiracion: string
}

export interface CrearGrupoRequest {
  nombre: string
  fechaInicio: string
  hijosIds: string[]
  opciones: OpcionVotacionGrupo[]
}

export interface CreacionGrupoResponse {
  grupo: Grupo
  ciclo: CicloLectivoGrupo
  hijosIds: string[]
  votacion: VotacionGrupo
  invitacion: InvitacionGrupo
}

export interface ConsultaVotacionIngreso {
  votacionId: string
  cicloLectivoId: string
  estado: string
  fechaVencimiento: string
  opciones: OpcionVotacionGrupo[]
  indiceElegido: IndiceGrupo | null
  cantidadUnidades: number | null
}

export interface ConsultaInvitacionResponse {
  grupoId: string
  nombre: string
  votacion: ConsultaVotacionIngreso
}

export interface IngresarGrupoRequest {
  codigo: string
  hijosIds: string[]
  votacionId: string
  aceptaCondiciones: boolean
  indiceVotado?: IndiceGrupo
  indiceAceptado?: IndiceGrupo
  cantidadAceptada?: number
}

export interface IngresoGrupoResponse {
  grupo: Grupo
  cicloLectivoId: string
  hijosIds: string[]
  votacion: VotacionGrupo
  requiereVotar: boolean
}

export interface HijosGrupoResponse {
  grupoId: string
  hijosIds: string[]
}

// Obtener los grupos a los que pertenece mi cuenta.
export function obtenerMisGrupos(): Promise<Grupo[]> {
  return api.get<Grupo[]>('/api/grupos/mis-grupos')
}

// Crear un grupo con su ciclo, votación e invitación.
export function crearGrupo(
  datos: CrearGrupoRequest,
): Promise<CreacionGrupoResponse> {
  return api.post<CreacionGrupoResponse>(
    '/api/grupos',
    datos,
  )
}

// Consultar una invitación antes de ingresar.
export function consultarInvitacion(
  codigo: string,
): Promise<ConsultaInvitacionResponse> {
  return api.post<ConsultaInvitacionResponse>(
    '/api/grupos/invitaciones/consultar',
    { codigo: codigo.trim() },
  )
}

// Ingresar a un grupo mediante una invitación.
export function ingresarGrupo(
  datos: IngresarGrupoRequest,
): Promise<IngresoGrupoResponse> {
  return api.post<IngresoGrupoResponse>(
    '/api/grupos/ingresar',
    datos,
  )
}

// Generar un nuevo código de invitación.
export function regenerarInvitacion(
  grupoId: string,
): Promise<InvitacionGrupo> {
  return api.post<InvitacionGrupo>(
    `/api/grupos/${grupoId}/invitaciones/regenerar`,
  )
}

// Actualizar los hijos que participan en un grupo.
export function actualizarMisHijosDelGrupo(
  grupoId: string,
  hijosIds: string[],
): Promise<HijosGrupoResponse> {
  return api.put<HijosGrupoResponse>(
    `/api/grupos/${grupoId}/mis-hijos`,
    { hijosIds },
  )
}