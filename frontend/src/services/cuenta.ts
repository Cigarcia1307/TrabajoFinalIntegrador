import { api } from './http'
import type { Participante } from '../types/api'

export interface ActualizarCuentaRequest {
  nombre: string
  apellido: string
  telefono?: string
  cbuAlias?: string
}

export interface AgregarBeneficiarioRequest {
  nombre: string
  fechaNacimiento: string
}

// Consultar los datos de mi cuenta.
export function obtenerMiCuenta(): Promise<Participante> {
  return api.get<Participante>('/api/cuenta')
}

// Actualizar mis datos personales y de cobro.
export function actualizarMiCuenta(
  datos: ActualizarCuentaRequest,
): Promise<Participante> {
  return api.put<Participante>('/api/cuenta', datos)
}

// Agregar un hijo a mi cuenta.
export function agregarHijoAMiCuenta(
  datos: AgregarBeneficiarioRequest,
): Promise<Participante> {
  return api.post<Participante>(
    '/api/cuenta/beneficiarios',
    datos,
  )
}