import { useCallback, useEffect, useState } from 'react'
import {
  actualizarAporte,
  actualizarAporteDeGrupo,
  estaCongelado,
  listarIndices,
  obtenerColecta,
  obtenerIndiceVigente,
  obtenerMiAporte,
  obtenerParticipante,
  obtenerUsuarioActual,
  obtenerAportesDeGrupo,
  obtenerColectaDeGrupo,
  obtenerCotizacionActual,
  obtenerRecaudadorDeColectaGrupo,
  obtenerVotacionGrupo,
} from '../../../services'
import type { Aporte, Colecta, Indice, IndiceId, Participante, UsuarioActual } from '../../../types/api'

export interface DatosMiAporte {
  usuario: UsuarioActual
  colecta: Colecta
  /** null si el usuario es el padre del cumpleañero (no aporta a su propia colecta). */
  aporte: Aporte | null
  /** null solo si la colecta no se congeló y la votación del índice del ciclo todavía no cerró. */
  indice: Indice | null
  /** Unidades por participante: las congeladas en la colecta, o las del ciclo si todavía no se congeló. */
  cantidadUnidades: number
  recaudador: Pick<Participante, 'id' | 'nombre' | 'apellido' | 'cbuAlias'>
  /** Monto a mostrar: el congelado, o una estimación con la cotización de hoy. */
  monto: number
  congelado: boolean
  /** Fecha de la cotización usada para estimar (solo si no está congelado). */
  fechaEstimacion: string | null
}

export interface ContextoAportesGrupo {
  grupoId: string
  cicloLectivoId: string
}

type Estado =
  | { tipo: 'cargando' }
  | { tipo: 'error'; mensaje: string }
  | { tipo: 'listo'; datos: DatosMiAporte }

async function cargar(
  colectaId: string,
  contexto?: ContextoAportesGrupo,
): Promise<DatosMiAporte> {
  const [usuario, colecta, indices] = await Promise.all([
    obtenerUsuarioActual(),
    contexto
      ? obtenerColectaDeGrupo(contexto.grupoId, contexto.cicloLectivoId, colectaId)
      : obtenerColecta(colectaId),
    listarIndices(),
  ])

  const [aporte, recaudador] = contexto
    ? await Promise.all([
        obtenerAportesDeGrupo(contexto.grupoId, contexto.cicloLectivoId, colectaId)
          .then((aportes) => aportes.find((item) => item.padreId === usuario.id) ?? null),
        obtenerRecaudadorDeColectaGrupo(
          contexto.grupoId,
          contexto.cicloLectivoId,
          colectaId,
        ),
      ])
    : await Promise.all([
        obtenerMiAporte(colectaId, usuario.id),
        obtenerParticipante(colecta.recaudadorId),
      ])

  // Congelada: el índice, la cantidad y el monto ya quedaron fijos en la colecta.
  const congelado = estaCongelado(colecta.montoIndividualPesos)
  if (congelado) {
    const indice = buscarIndice(indices, colecta.indiceReferencia)
    const cantidadUnidades = colecta.cantidadUnidades ?? 0
    return { usuario, colecta, aporte, indice, cantidadUnidades, recaudador, monto: colecta.montoIndividualPesos, congelado, fechaEstimacion: null }
  }

  // Sin congelar: rige el índice elegido para el ciclo (fijo todo el año).
  const vigente = contexto
    ? await obtenerVotacionGrupo(contexto.grupoId).then((votacion) => {
        if (!votacion.indiceElegido || votacion.cantidadUnidades == null) return null
        return {
          indice: votacion.indiceElegido,
          cantidadUnidades: votacion.cantidadUnidades,
        }
      })
    : await obtenerIndiceVigente()
  if (!vigente) {
    return { usuario, colecta, aporte, indice: null, cantidadUnidades: 0, recaudador, monto: 0, congelado, fechaEstimacion: null }
  }
  const cotizacion = await obtenerCotizacionActual(vigente.indice)
  return {
    usuario,
    colecta,
    aporte,
    indice: buscarIndice(indices, vigente.indice),
    cantidadUnidades: vigente.cantidadUnidades,
    recaudador,
    monto: vigente.cantidadUnidades * cotizacion.valorUnitarioArs,
    congelado,
    fechaEstimacion: cotizacion.fecha,
  }
}

function buscarIndice(indices: Indice[], id: IndiceId): Indice {
  const indice = indices.find((i) => i.id === id)
  if (!indice) throw new Error('No se encontró el índice de referencia de la colecta')
  return indice
}

/**
 * Todo lo que necesita la vista del participante para una colecta:
 * su aporte, el monto (congelado o estimado) y a quién transferirle.
 */
export function useMiAporte(
  colectaId: string,
  contexto?: ContextoAportesGrupo,
) {
  const [estado, setEstado] = useState<Estado>({ tipo: 'cargando' })
  const [version, setVersion] = useState(0)
  const [guardando, setGuardando] = useState(false)
  const grupoId = contexto?.grupoId
  const cicloLectivoId = contexto?.cicloLectivoId

  useEffect(() => {
    let vigente = true
    const grupo = grupoId && cicloLectivoId ? { grupoId, cicloLectivoId } : undefined
    cargar(colectaId, grupo)
      .then((datos) => vigente && setEstado({ tipo: 'listo', datos }))
      .catch((e: unknown) =>
        vigente && setEstado({ tipo: 'error', mensaje: e instanceof Error ? e.message : 'Error inesperado' }),
      )
    return () => {
      vigente = false
    }
  }, [colectaId, grupoId, cicloLectivoId, version])

  /** El participante decide si participa o no en esta colecta. */
  const responder = useCallback(
    async (participa: boolean) => {
      if (estado.tipo !== 'listo') return
      setGuardando(true)
      try {
        if (grupoId && cicloLectivoId) {
          await actualizarAporteDeGrupo(
            grupoId,
            cicloLectivoId,
            colectaId,
            estado.datos.usuario.id,
            { participa },
          )
        } else {
          await actualizarAporte(colectaId, estado.datos.usuario.id, { participa })
        }
        setVersion((v) => v + 1)
      } finally {
        setGuardando(false)
      }
    },
    [colectaId, estado, grupoId, cicloLectivoId],
  )

  return { estado, guardando, responder }
}
