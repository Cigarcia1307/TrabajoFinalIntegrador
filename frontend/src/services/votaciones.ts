import { api } from './http'
import type {
  IndiceGrupo,
  VotacionGrupo,
} from './grupos'

// Consultar la votación del grupo.
export function obtenerVotacionGrupo(
  grupoId: string,
): Promise<VotacionGrupo> {
  return api.get<VotacionGrupo>(
    `/api/grupos/${grupoId}/votacion`,
  )
}

// Registrar o modificar mi voto.
export function votarEnGrupo(
  grupoId: string,
  indice: IndiceGrupo,
): Promise<VotacionGrupo> {
  return api.post<VotacionGrupo>(
    `/api/grupos/${grupoId}/votacion/votar`,
    { indice },
  )
}

// Resolver un empate de la votación.
export function desempatarVotacionGrupo(
  grupoId: string,
  indice: IndiceGrupo,
): Promise<VotacionGrupo> {
  return api.post<VotacionGrupo>(
    `/api/grupos/${grupoId}/votacion/desempatar`,
    { indice },
  )
}