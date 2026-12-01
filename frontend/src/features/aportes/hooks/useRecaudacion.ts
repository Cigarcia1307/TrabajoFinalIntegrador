import { useCallback, useEffect, useState } from 'react'
import {
  ErrorApi,
  actualizarAporte,
  actualizarAporteDeGrupo,
  estaCongelado,
  listarIndices,
  listarParticipantes,
  obtenerAportes,
  obtenerColecta,
  obtenerResumen,
  obtenerAportesDeGrupo,
  obtenerColectaDeGrupo,
  obtenerResumenDeGrupo,
  listarParticipantesGrupo,
  obtenerRecaudadorDeColectaGrupo,
} from '../../../services'
import type { Aporte, Colecta, Indice, Participante, ResumenColecta } from '../../../types/api'

type ParticipanteVisible = Pick<Participante, 'id' | 'nombre' | 'apellido'>
type RecaudadorVisible = ParticipanteVisible & Pick<Participante, 'cbuAlias'>

export interface FilaAporte {
  aporte: Aporte
  participante: ParticipanteVisible | undefined
}

export interface DatosRecaudacion {
  colecta: Colecta
  resumen: ResumenColecta
  filas: FilaAporte[]
  congelado: boolean
  /** Para armar los recordatorios: alias del recaudador y unidades del índice. */
  recaudador: RecaudadorVisible | undefined
  indice: Indice | null
}

export interface ContextoRecaudacionGrupo {
  grupoId: string
  cicloLectivoId: string
}

type Estado =
  | { tipo: 'cargando' }
  | { tipo: 'error'; mensaje: string }
  | { tipo: 'listo'; datos: DatosRecaudacion }

/** Orden de la lista: primero lo que requiere acción del recaudador. */
function prioridad(a: Aporte): number {
  if (a.participa === true && !a.pagado) return 0 // pendiente de pago
  if (a.participa === null) return 1 // sin responder
  if (a.pagado) return 2 // pagado
  return 3 // no participa
}

async function cargar(
  colectaId: string,
  contexto?: ContextoRecaudacionGrupo,
): Promise<DatosRecaudacion> {
  const [colecta, aportes, resumen, participantes, indices, recaudadorGrupo] = await Promise.all([
    contexto
      ? obtenerColectaDeGrupo(contexto.grupoId, contexto.cicloLectivoId, colectaId)
      : obtenerColecta(colectaId),
    contexto
      ? obtenerAportesDeGrupo(contexto.grupoId, contexto.cicloLectivoId, colectaId)
      : obtenerAportes(colectaId),
    contexto
      ? obtenerResumenDeGrupo(contexto.grupoId, contexto.cicloLectivoId, colectaId)
      : obtenerResumen(colectaId),
    contexto ? listarParticipantesGrupo(contexto.grupoId) : listarParticipantes(),
    listarIndices(),
    contexto
      ? obtenerRecaudadorDeColectaGrupo(
          contexto.grupoId,
          contexto.cicloLectivoId,
          colectaId,
        )
      : Promise.resolve(undefined),
  ])
  const filas = aportes
    .map((aporte) => ({ aporte, participante: participantes.find((p) => p.id === aporte.padreId) }))
    .sort((x, y) => prioridad(x.aporte) - prioridad(y.aporte))
  const recaudadorLegado = participantes.find((p) => p.id === colecta.recaudadorId)
  const aliasRecaudador =
    recaudadorLegado && 'cbuAlias' in recaudadorLegado
      ? recaudadorLegado.cbuAlias
      : undefined
  const recaudador = recaudadorGrupo
    ?? (!contexto && recaudadorLegado && typeof aliasRecaudador === 'string'
      ? {
          id: recaudadorLegado.id,
          nombre: recaudadorLegado.nombre,
          apellido: recaudadorLegado.apellido,
          cbuAlias: aliasRecaudador,
        }
      : undefined)
  return {
    colecta,
    resumen,
    filas,
    congelado: estaCongelado(colecta.montoIndividualPesos),
    recaudador,
    indice: indices.find((i) => i.id === colecta.indiceReferencia) ?? null,
  }
}

/**
 * Vista del recaudador de UNA colecta: estado de todos y resumen.
 * El backend (y los mocks) devuelven 403 si el usuario no es el recaudador.
 */
export function useRecaudacion(
  colectaId: string,
  contexto?: ContextoRecaudacionGrupo,
) {
  const [estado, setEstado] = useState<Estado>({ tipo: 'cargando' })
  const [version, setVersion] = useState(0)
  const [guardandoId, setGuardandoId] = useState<string | null>(null)
  const [errorAccion, setErrorAccion] = useState<string | null>(null)
  const grupoId = contexto?.grupoId
  const cicloLectivoId = contexto?.cicloLectivoId

  useEffect(() => {
    let vigente = true
    const grupo = grupoId && cicloLectivoId ? { grupoId, cicloLectivoId } : undefined
    cargar(colectaId, grupo)
      .then((datos) => vigente && setEstado({ tipo: 'listo', datos }))
      .catch((e: unknown) => {
        if (!vigente) return
        const mensaje =
          e instanceof ErrorApi && e.status === 403
            ? 'Solo el recaudador de esta colecta puede ver este panel.'
            : e instanceof Error
              ? e.message
              : 'Error inesperado'
        setEstado({ tipo: 'error', mensaje })
      })
    return () => {
      vigente = false
    }
  }, [colectaId, grupoId, cicloLectivoId, version])

  /** Registra (o deshace) el pago de un participante. */
  const marcarPago = useCallback(
    async (padreId: string, pagado: boolean) => {
      setGuardandoId(padreId)
      setErrorAccion(null)
      try {
        if (grupoId && cicloLectivoId) {
          await actualizarAporteDeGrupo(
            grupoId,
            cicloLectivoId,
            colectaId,
            padreId,
            { pagado },
          )
        } else {
          await actualizarAporte(colectaId, padreId, { pagado })
        }
        setVersion((v) => v + 1)
      } catch (e) {
        setErrorAccion(e instanceof Error ? e.message : 'No se pudo registrar el pago')
      } finally {
        setGuardandoId(null)
      }
    },
    [colectaId, grupoId, cicloLectivoId],
  )

  return { estado, guardandoId, errorAccion, marcarPago }
}
