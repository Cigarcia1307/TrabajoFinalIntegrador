import { useState } from 'react'
import { AvisoExito, Boton, Card } from '../../../components/ui'
import { cambiarVoluntarioRueda } from '../../../services'
import type { RuedaDelAnio } from '../../../types/api'

/**
 * Con la rueda armada: quiénes son el voluntario titular y el suplente, y quién recauda
 * el primer cumple. Si el titular avisa que no puede, la organizadora pasa el primer cumple
 * al suplente (u otra familia), mientras ninguna colecta haya empezado a cobrarse.
 */
export function VoluntariosDeLaRueda({ rueda, onCambio }: { rueda: RuedaDelAnio; onCambio: () => void }) {
  const titular = rueda.voluntarios.find((v) => v.rol === 'TITULAR')
  const suplente = rueda.voluntarios.find((v) => v.rol === 'SUPLENTE')
  const actualId = rueda.voluntarioId
  const actualNombre = rueda.colectas[0]?.recaudadorNombre
  const primerCumple = rueda.colectas[0]?.beneficiarioNombre

  const [elegida, setElegida] = useState('')
  const [confirmando, setConfirmando] = useState<{ id: string; nombre: string } | null>(null)
  const [enviando, setEnviando] = useState(false)
  const [error, setError] = useState('')
  const [exito, setExito] = useState('')

  async function confirmar() {
    if (!confirmando) return
    setEnviando(true)
    setError('')
    try {
      await cambiarVoluntarioRueda(rueda.anio, confirmando.id)
      setExito(`Listo: ahora ${confirmando.nombre} recauda el cumple de ${primerCumple}. La rueda se reacomodó.`)
      setConfirmando(null)
      setElegida('')
      onCambio()
    } catch (e) {
      setError(e instanceof Error ? e.message : 'No se pudo cambiar el voluntario.')
      setConfirmando(null)
    } finally {
      setEnviando(false)
    }
  }

  const otras = rueda.familias.filter((f) => f.participanteId !== actualId)

  return (
    <Card className="flex flex-col gap-4">
      <div>
        <h2 className="text-h3 font-extrabold">Familias voluntarias</h2>
        <p className="mt-1 text-body text-texto-suave">
          El voluntario recauda el primer cumple del año. Si no puede, lo reemplaza el suplente.
        </p>
      </div>

      <dl className="grid gap-3 sm:grid-cols-2">
        <FichaVoluntario
          rol="Titular"
          nombre={titular?.nombre}
          recauda={titular?.participanteId === actualId}
          primerCumple={primerCumple}
        />
        <FichaVoluntario
          rol="Suplente"
          nombre={suplente?.nombre}
          recauda={suplente?.participanteId === actualId}
          primerCumple={primerCumple}
        />
      </dl>

      {actualId && actualId !== titular?.participanteId && actualId !== suplente?.participanteId && (
        <p className="text-body">
          El cumple de {primerCumple} lo recauda <strong>{actualNombre}</strong>, elegida por la organización.
        </p>
      )}

      {exito && <AvisoExito>{exito}</AvisoExito>}
      {error && (
        <p role="alert" className="rounded-control border-2 border-error bg-error-bg p-3 font-bold text-error">
          {error}
        </p>
      )}

      {!rueda.sePuedeCambiarVoluntario ? (
        <p className="text-caption text-texto-suave">
          Las colectas ya empezaron a cobrarse, así que el voluntario ya no se puede cambiar.
        </p>
      ) : confirmando ? (
        <div className="flex flex-col gap-3 rounded-control border-2 border-tinta p-4">
          <p className="text-body">
            <strong>
              ¿Pasamos el cumple de {primerCumple} a {confirmando.nombre}?
            </strong>{' '}
            Se vuelve a calcular quién recauda cada cumple, así nadie recauda dos veces.
          </p>
          <div className="flex flex-wrap gap-3">
            <Boton onClick={() => void confirmar()} disabled={enviando}>
              {enviando ? 'Cambiando…' : 'Sí, cambiar'}
            </Boton>
            <Boton variante="secundario" onClick={() => setConfirmando(null)} disabled={enviando}>
              Cancelar
            </Boton>
          </div>
        </div>
      ) : (
        <div className="flex flex-col gap-3 border-t border-borde pt-4">
          {suplente && suplente.participanteId !== actualId ? (
            <>
              <p className="text-caption text-texto-suave">
                Si el titular te avisa que no puede, pasale el cumple al suplente. Se reacomoda la rueda para que nadie
                recaude dos veces.
              </p>
              <Boton
                variante="secundario"
                className="w-full sm:w-fit"
                onClick={() => setConfirmando({ id: suplente.participanteId, nombre: suplente.nombre })}
              >
                El titular no puede: pasarle el cumple a {suplente.nombre}
              </Boton>
            </>
          ) : (
            <label className="flex flex-col gap-2 font-bold">
              {suplente
                ? 'Si el suplente tampoco puede, elegí otra familia'
                : 'No hay suplente. Si el voluntario no puede, elegí otra familia'}
              <div className="flex flex-col gap-2 sm:flex-row">
                <select
                  value={elegida}
                  onChange={(e) => setElegida(e.target.value)}
                  className="min-h-12 flex-1 rounded-control border border-borde-control bg-superficie px-3 font-normal"
                >
                  <option value="">Elegí una familia</option>
                  {otras.map((f) => (
                    <option key={f.participanteId} value={f.participanteId}>
                      {f.nombre}
                    </option>
                  ))}
                </select>
                <Boton
                  variante="secundario"
                  disabled={!elegida}
                  onClick={() => {
                    const f = otras.find((x) => x.participanteId === elegida)
                    if (f) setConfirmando({ id: f.participanteId, nombre: f.nombre })
                  }}
                >
                  Cambiar
                </Boton>
              </div>
            </label>
          )}
        </div>
      )}
    </Card>
  )
}

function FichaVoluntario({
  rol,
  nombre,
  recauda,
  primerCumple,
}: {
  rol: string
  nombre?: string
  recauda: boolean
  primerCumple?: string
}) {
  return (
    <div
      className="flex flex-col gap-1 rounded-control p-4"
      style={
        recauda
          ? {
              background: 'color-mix(in srgb, var(--color-confeti-lila) 30%, var(--color-superficie))',
              boxShadow: 'inset 0 0 0 2px var(--color-confeti-lila)',
            }
          : { background: 'var(--color-fondo)' }
      }
    >
      <dt className="text-caption font-bold tracking-wider text-texto-suave uppercase">{rol}</dt>
      <dd className="font-extrabold">{nombre ?? 'Nadie se postuló'}</dd>
      {recauda && <dd className="text-caption font-bold">Recauda el cumple de {primerCumple}</dd>}
    </div>
  )
}
