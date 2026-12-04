import { useState } from 'react'
import { HandCoins } from 'lucide-react'
import { AvisoExito, Boton, Card } from '../../../components/ui'
import { cambiarVoluntarioRueda } from '../../../services'
import type { RuedaDelAnio } from '../../../types/api'

type Postulado = RuedaDelAnio['voluntarios'][number]

/**
 * Con la rueda armada: quién recauda el primer cumple (y por qué) y quiénes se postularon.
 * Si quien recauda no puede, la organizadora le pasa el cumple a un postulado (o a otra
 * familia), mientras ninguna colecta haya empezado a cobrarse.
 */
export function VoluntariosDeLaRueda({ rueda, onCambio }: { rueda: RuedaDelAnio; onCambio: () => void }) {
  const titular = rueda.voluntarios.find((v) => v.rol === 'TITULAR')
  const suplente = rueda.voluntarios.find((v) => v.rol === 'SUPLENTE')
  const actualId = rueda.voluntarioId
  const actualNombre = rueda.colectas[0]?.recaudadorNombre ?? 'Sin elegir'
  const primerCumple = rueda.colectas[0]?.beneficiarioNombre
  const rolActual = rueda.voluntarios.find((v) => v.participanteId === actualId)?.rol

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

  // Postulados a los que se les puede pasar el cumple (los que no lo están recaudando).
  const disponibles = [titular, suplente].filter((v): v is Postulado => !!v && v.participanteId !== actualId)
  const otras = rueda.familias.filter((f) => f.participanteId !== actualId)

  const selector = (
    <label className="flex flex-col gap-2 font-bold">
      {rueda.voluntarios.length === 0 ? 'Nadie se postuló: elegí una familia' : 'Elegí otra familia'}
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
  )

  function textoBoton(v: Postulado) {
    const rol = v.rol === 'TITULAR' ? 'titular' : 'suplente'
    // "El titular no puede" solo tiene sentido si el que recauda es el titular.
    return rolActual === 'TITULAR' && v.rol === 'SUPLENTE'
      ? `El titular no puede: pasarle el cumple a ${v.nombre}`
      : `Pasarle el cumple a ${v.nombre} (${rol})`
  }

  return (
    <Card className="flex flex-col gap-4">
      <div>
        <h2 className="text-h3 font-extrabold">Primer cumple y voluntarios</h2>
        <p className="mt-1 text-body text-texto-suave">
          El primer cumple del año no tiene un cumple anterior: lo recauda una familia voluntaria.
        </p>
      </div>

      <div
        className="flex items-start gap-3 rounded-control p-4"
        style={{
          background: 'color-mix(in srgb, var(--color-confeti-lila) 30%, var(--color-superficie))',
          boxShadow: 'inset 0 0 0 2px var(--color-confeti-lila)',
        }}
      >
        <HandCoins size={22} className="mt-0.5 shrink-0" aria-hidden />
        <div>
          <p className="text-caption font-bold tracking-wider text-texto-suave uppercase">
            Recauda el cumple de {primerCumple}
          </p>
          <p className="text-lead font-extrabold">{actualNombre}</p>
          <p className="text-caption font-bold">
            {rolActual === 'TITULAR'
              ? 'Voluntario titular'
              : rolActual === 'SUPLENTE'
                ? 'Voluntario suplente'
                : 'Elegida por la organización'}
          </p>
        </div>
      </div>

      <div>
        <p className="text-caption font-bold tracking-wider text-texto-suave uppercase">Se postularon</p>
        <dl className="mt-2 grid gap-2 sm:grid-cols-2">
          <Postulacion rol="Titular" nombre={titular?.nombre} />
          <Postulacion rol="Suplente" nombre={suplente?.nombre} />
        </dl>
      </div>

      {exito && <AvisoExito>{exito}</AvisoExito>}
      {error && (
        <p role="alert" className="rounded-control border-2 border-error bg-error-bg p-3 font-bold text-error">
          {error}
        </p>
      )}

      {!rueda.sePuedeCambiarVoluntario ? (
        <p className="text-caption text-texto-suave">
          Las colectas ya empezaron a cobrarse, así que quién recauda el primer cumple ya no se puede cambiar.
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
          <p className="text-caption text-texto-suave">
            Si {actualNombre} te avisa que no puede, pasale el cumple a otra familia. Se reacomoda la rueda para que
            nadie recaude dos veces.
          </p>
          {disponibles.length > 0 ? (
            <>
              <div className="flex flex-col gap-2 sm:flex-row sm:flex-wrap">
                {disponibles.map((v) => (
                  <Boton
                    key={v.participanteId}
                    variante="secundario"
                    className="w-full sm:w-fit"
                    onClick={() => setConfirmando({ id: v.participanteId, nombre: v.nombre })}
                  >
                    {textoBoton(v)}
                  </Boton>
                ))}
              </div>
              {/* Por si tampoco pueden los postulados. */}
              <details className="group">
                <summary className="min-h-11 cursor-pointer text-caption font-bold underline underline-offset-4">
                  Ninguno puede: elegir otra familia
                </summary>
                <div className="pt-2">{selector}</div>
              </details>
            </>
          ) : (
            selector
          )}
        </div>
      )}
    </Card>
  )
}

function Postulacion({ rol, nombre }: { rol: string; nombre?: string }) {
  return (
    <div className="flex flex-col gap-0.5 rounded-control bg-fondo px-4 py-3">
      <dt className="text-caption text-texto-suave">{rol}</dt>
      <dd className="font-bold">{nombre ?? 'Nadie se postuló'}</dd>
    </div>
  )
}
