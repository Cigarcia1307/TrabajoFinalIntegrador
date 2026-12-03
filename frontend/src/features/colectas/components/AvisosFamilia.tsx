import { useEffect, useState } from 'react'
import { obtenerUsuarioActual } from '../../../services'
import { marcarAvisoFechaVisto, obtenerParticipante } from '../../../services/participantes'
import type { Participante } from '../../../types/api'
import { AvisoResultadoFecha } from '../../participantes/components/AvisoResultadoFecha'

/**
 * En Inicio, para la familia: cómo terminaron sus pedidos de cambio de fecha
 * (aprobado o no), hasta que toca "Entendido". Si no hay nada que contar, no muestra nada.
 */
export function AvisosFamilia() {
  const [participante, setParticipante] = useState<Participante | null>(null)
  const [guardando, setGuardando] = useState(false)

  useEffect(() => {
    let vigente = true
    obtenerUsuarioActual()
      .then((usuario) => obtenerParticipante(usuario.id))
      .then((p) => vigente && setParticipante(p))
      .catch(() => undefined)
    return () => {
      vigente = false
    }
  }, [])

  async function entendido(indice: number) {
    if (!participante) return
    setGuardando(true)
    try {
      setParticipante(await marcarAvisoFechaVisto(participante.id, indice))
    } finally {
      setGuardando(false)
    }
  }

  const conAviso = (participante?.hijos ?? [])
    .map((hijo, indice) => ({ hijo, indice }))
    .filter(({ hijo }) => hijo.resultadoUltimaSolicitud)

  if (conAviso.length === 0) return null

  return (
    <div className="flex flex-col gap-3">
      {conAviso.map(({ hijo, indice }) => (
        <AvisoResultadoFecha
          key={`${hijo.nombre}-${indice}`}
          hijo={hijo}
          guardando={guardando}
          onEntendido={() => void entendido(indice)}
        />
      ))}
    </div>
  )
}
