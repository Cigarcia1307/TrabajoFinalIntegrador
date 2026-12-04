import { useCallback, useEffect, useState } from 'react'
import { ShieldCheck } from 'lucide-react'
import { AvisoExito, Boton, Card, PillEstado } from '../../../components/ui'
import { actualizarAporte, obtenerAportes } from '../../../services'
import { formatearFechaCorta } from '../../../lib/formato'
import type { Aporte, Colecta, Participante } from '../../../types/api'

/**
 * Solo la organización: los pagos de una colecta. Un pago confirmado por el recaudador queda
 * trabado; si hubo un error o un conflicto, la organización es la única que lo puede anular.
 */
export function PagosOrganizacion({ colecta, participantes }: { colecta: Colecta; participantes: Participante[] }) {
  const [aportes, setAportes] = useState<Aporte[] | null>(null)
  const [confirmando, setConfirmando] = useState<string | null>(null)
  const [guardando, setGuardando] = useState(false)
  const [error, setError] = useState('')
  const [exito, setExito] = useState('')
  const [version, setVersion] = useState(0)
  const recargar = useCallback(() => setVersion((v) => v + 1), [])

  useEffect(() => {
    let vigente = true
    obtenerAportes(colecta.id)
      .then((a) => vigente && setAportes(a))
      .catch((e: unknown) => vigente && setError(e instanceof Error ? e.message : 'No se pudieron cargar los pagos.'))
    return () => {
      vigente = false
    }
  }, [colecta.id, version])

  const nombre = (id: string) => {
    const p = participantes.find((x) => x.id === id)
    return p ? `${p.nombre} ${p.apellido}` : 'Familia'
  }

  async function anular(padreId: string) {
    setGuardando(true)
    setError('')
    try {
      await actualizarAporte(colecta.id, padreId, { pagado: false })
      setExito(`Se anuló el pago de ${nombre(padreId)}. La familia ve el aviso en Mis aportes.`)
      setConfirmando(null)
      recargar()
    } catch (e) {
      setError(e instanceof Error ? e.message : 'No se pudo anular el pago.')
    } finally {
      setGuardando(false)
    }
  }

  if (!aportes) return null
  const abierta = colecta.estadoColecta === 'en_recaudacion'

  return (
    <Card className="flex flex-col gap-4">
      <div>
        <h2 className="flex items-center gap-2 text-h3 font-extrabold">
          <ShieldCheck size={22} aria-hidden />
          Pagos (solo la organización)
        </h2>
        <p className="mt-1 text-caption text-texto-suave">
          El recaudador confirma los pagos y no los puede deshacer. Si hubo un error, solo vos podés anular uno: la
          familia ve el aviso.
        </p>
      </div>

      {exito && <AvisoExito>{exito}</AvisoExito>}
      {error && (
        <p role="alert" className="rounded-control border-2 border-error bg-error-bg p-3 font-bold text-error">
          {error}
        </p>
      )}

      <ul className="divide-y divide-borde">
        {aportes.map((a) => (
          <li key={a.padreId} className="flex flex-col gap-2 py-3 sm:flex-row sm:items-center sm:justify-between">
            <div className="flex flex-col items-start gap-1">
              <span className="font-bold">{nombre(a.padreId)}</span>
              {a.pagado ? (
                <PillEstado
                  estado="pagado"
                  etiqueta={a.fechaPago ? `Confirmado el ${formatearFechaCorta(a.fechaPago)}` : 'Confirmado'}
                />
              ) : a.participa === false ? (
                <PillEstado estado="no-participa" />
              ) : (
                <PillEstado
                  estado="pendiente"
                  etiqueta={
                    a.transferenciaInformadaEl
                      ? `Avisó que transfirió el ${formatearFechaCorta(a.transferenciaInformadaEl)}`
                      : a.participa === null
                        ? 'Sin responder'
                        : 'Pendiente'
                  }
                />
              )}
              {a.pagoAnuladoEl && !a.pagado && (
                <span className="text-caption text-error">Pago anulado el {formatearFechaCorta(a.pagoAnuladoEl)}</span>
              )}
            </div>

            {abierta &&
              a.pagado &&
              (confirmando === a.padreId ? (
                <div className="flex flex-wrap items-center gap-2">
                  <span className="text-caption font-bold">¿Anular este pago?</span>
                  <Boton className="min-h-11 text-caption" disabled={guardando} onClick={() => void anular(a.padreId)}>
                    {guardando ? 'Anulando…' : 'Sí, anular'}
                  </Boton>
                  <Boton variante="texto" className="text-caption" onClick={() => setConfirmando(null)}>
                    Cancelar
                  </Boton>
                </div>
              ) : (
                <Boton variante="texto" className="text-caption" onClick={() => setConfirmando(a.padreId)}>
                  Anular pago
                </Boton>
              ))}
          </li>
        ))}
      </ul>
    </Card>
  )
}
