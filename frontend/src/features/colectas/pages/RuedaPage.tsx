import { useEffect, useState } from 'react'
import { Link } from 'react-router'
import { ArrowRight, HandCoins, Info, TriangleAlert } from 'lucide-react'
import { AvisoExito, Boton, Card, EncabezadoPagina } from '../../../components/ui'
import { colorCumpleanero } from '../../../lib/confeti'
import { VoluntariosDeLaRueda } from '../components/VoluntariosDeLaRueda'
import { armarRueda, listarCiclos, obtenerRueda, obtenerUsuarioActual } from '../../../services'
import type { ColectaDeLaRueda, RuedaDelAnio } from '../../../types/api'

/**
 * Rueda del año (solo la organizadora).
 * Antes de armarla: vista previa del orden de los cumples, elegir quién recauda el primero
 * y armarla. Después: la rueda real, para consultar.
 */
export function RuedaPage() {
  const [esOrganizadora, setEsOrganizadora] = useState<boolean | null>(null)
  const [anio, setAnio] = useState<number | null>(null)
  const [rueda, setRueda] = useState<RuedaDelAnio | null>(null)
  const [voluntarioId, setVoluntarioId] = useState<string | undefined>(undefined)
  const [error, setError] = useState('')
  const [confirmando, setConfirmando] = useState(false)
  const [armando, setArmando] = useState(false)
  const [armadaRecien, setArmadaRecien] = useState(false)

  useEffect(() => {
    let vigente = true
    Promise.all([obtenerUsuarioActual(), listarCiclos()])
      .then(([usuario, ciclos]) => {
        if (!vigente) return
        setEsOrganizadora(usuario.rol === 'ADMINISTRADOR')
        const activo = ciclos.filter((c) => c.activo).sort((a, b) => b.anio - a.anio)[0]
        if (activo) setAnio(activo.anio)
        else setError('Todavía no hay un ciclo lectivo activo.')
      })
      .catch((e: unknown) => vigente && setError(e instanceof Error ? e.message : 'No se pudo cargar la rueda.'))
    return () => {
      vigente = false
    }
  }, [])

  // Se vuelve a pedir al cambiar el voluntario o después de armarla (version).
  const [version, setVersion] = useState(0)

  useEffect(() => {
    if (anio === null || !esOrganizadora) return
    let vigente = true
    obtenerRueda(anio, voluntarioId)
      .then((r) => {
        if (!vigente) return
        setRueda(r)
        setError('')
      })
      .catch((e: unknown) => vigente && setError(e instanceof Error ? e.message : 'No se pudo cargar la rueda.'))
    return () => {
      vigente = false
    }
  }, [anio, esOrganizadora, voluntarioId, version])

  async function confirmarArmado() {
    if (!anio || !rueda?.voluntarioId) return
    setArmando(true)
    try {
      await armarRueda(anio, rueda.voluntarioId)
      setConfirmando(false)
      setArmadaRecien(true)
      // El aviso de éxito está arriba: llevamos la pantalla hasta ahí.
      window.scrollTo({ top: 0, behavior: 'smooth' })
      setVersion((v) => v + 1)
    } catch (e) {
      setError(e instanceof Error ? e.message : 'No se pudo armar la rueda.')
      setConfirmando(false)
    } finally {
      setArmando(false)
    }
  }

  if (esOrganizadora === false) {
    return (
      <section className="flex flex-col gap-6">
        <EncabezadoPagina color="turquesa" etiqueta="Organización" titulo="Rueda del año" />
        <Card>
          <p>Esta pantalla es para la organizadora del grado. Las colectas del año las ves en Colectas.</p>
          <Link to="/colectas" className="mt-3 inline-block font-bold underline underline-offset-4">
            Ir a Colectas
          </Link>
        </Card>
      </section>
    )
  }

  const armada = rueda?.generada ?? false
  const cedida = rueda?.colectas.find((c) => c.turnoCedido)
  const voluntarioNombre = rueda?.colectas[0]?.recaudadorNombre
  // Quién se postuló como titular y como suplente, para marcarlo en la lista.
  const roles: Record<string, 'TITULAR' | 'SUPLENTE'> = Object.fromEntries(
    (rueda?.voluntarios ?? []).map((v) => [v.participanteId, v.rol]),
  )

  return (
    <section className="flex flex-col gap-6">
      <EncabezadoPagina
        color="turquesa"
        etiqueta="Organización"
        titulo={anio ? `Rueda del año ${anio}` : 'Rueda del año'}
        descripcion={
          armada
            ? 'La rueda está armada: estas son las colectas del año y quién recauda cada una.'
            : 'Revisá el orden de los cumples, elegí quién recauda el primero y armá la rueda. Una vez armada, el orden ya no cambia.'
        }
      />

      {armadaRecien && (
        <AvisoExito>
          ¡Listo! La rueda está armada. Las familias ya ven sus colectas y a quién le transfieren.
        </AvisoExito>
      )}

      {error && (
        <p role="alert" className="rounded-control border-2 border-error bg-error-bg p-4 font-bold text-error">
          {error}
        </p>
      )}

      {!rueda && !error && <p className="text-texto-suave">Cargando la rueda…</p>}

      {rueda && !armada && (
        <Card className="flex flex-col gap-4">
          <div>
            <h2 className="text-h3 font-extrabold">¿Quién recauda el primer cumple?</h2>
            <p className="mt-1 text-body text-texto-suave">
              El primer cumple del año no tiene un cumple anterior, así que lo recauda una familia voluntaria.
            </p>
          </div>

          <label className="flex flex-col gap-2 font-bold">
            Familia voluntaria
            <select
              value={rueda.voluntarioId ?? ''}
              onChange={(e) => setVoluntarioId(e.target.value || undefined)}
              className="min-h-12 rounded-control border border-borde-control bg-superficie px-3"
            >
              {!rueda.voluntarioId && <option value="">Elegí una familia</option>}
              {rueda.voluntarios.length > 0 && (
                <optgroup label="Se postularon">
                  {rueda.voluntarios.map((v) => (
                    <option key={v.participanteId} value={v.participanteId}>
                      {v.nombre} ({v.rol === 'TITULAR' ? 'titular' : 'suplente'})
                    </option>
                  ))}
                </optgroup>
              )}
              <optgroup label={rueda.voluntarios.length > 0 ? 'Otras familias' : 'Familias'}>
                {rueda.familias
                  .filter((f) => !rueda.voluntarios.some((v) => v.participanteId === f.participanteId))
                  .map((f) => (
                    <option key={f.participanteId} value={f.participanteId}>
                      {f.nombre}
                    </option>
                  ))}
              </optgroup>
            </select>
          </label>

          {rueda.voluntarios.length === 0 && (
            <p className="text-caption text-texto-suave">
              Nadie se postuló todavía como voluntario. Podés esperar a que alguien se ofrezca o elegir una familia que
              ya te dijo que sí.
            </p>
          )}
        </Card>
      )}

      {rueda && !armada && rueda.familiasSinHijos.length > 0 && (
        <div className="flex gap-3 rounded-control border border-pendiente/40 bg-pendiente-bg p-4 text-tinta">
          <TriangleAlert size={22} className="mt-0.5 shrink-0 text-pendiente" aria-hidden />
          <p>
            <strong>Estas familias todavía no cargaron a sus hijos:</strong> {rueda.familiasSinHijos.join(', ')}. Si
            armás la rueda ahora, no van a tener colecta. Igual aportan en los cumples de los demás.
          </p>
        </div>
      )}

      {rueda && (
        <Card className="flex flex-col gap-4">
          <div className="flex flex-wrap items-baseline justify-between gap-2">
            <h2 className="text-h3 font-extrabold">{armada ? 'Las colectas del año' : 'Así quedaría la rueda'}</h2>
            <p className="text-caption font-bold text-texto-suave">
              {rueda.colectas.length} {rueda.colectas.length === 1 ? 'cumple' : 'cumples'}
            </p>
          </div>

          {rueda.colectas.length === 0 ? (
            <p className="text-texto-suave">
              Todavía no hay hijos cargados. Cuando las familias carguen a sus hijos, acá vas a ver el orden de los
              cumples.
            </p>
          ) : (
            <ol className="flex flex-col">
              {rueda.colectas.map((c, i) => (
                <FilaColecta
                  key={`${c.orden}-${c.beneficiarioNombre}`}
                  colecta={c}
                  ultima={i === rueda.colectas.length - 1}
                  roles={roles}
                  voluntarioNombre={voluntarioNombre ?? ''}
                />
              ))}
            </ol>
          )}

          {cedida && voluntarioNombre && (
            <div className="flex gap-3 rounded-control bg-confeti-turquesa/20 p-4 text-tinta">
              <Info size={20} className="mt-0.5 shrink-0" aria-hidden />
              <p className="text-body">
                <strong>Nadie recauda dos veces.</strong> {voluntarioNombre} ya recauda el primer cumple, así que la
                colecta de {cedida.beneficiarioNombre}, que le tocaba, la recauda {cedida.recaudadorNombre}: es la
                familia del último cumple, que si no, no recaudaría en todo el año.
              </p>
            </div>
          )}
        </Card>
      )}

      {rueda && !armada && rueda.colectas.length > 0 && (
        <div className="flex flex-col gap-3">
          {!confirmando ? (
            <Boton onClick={() => setConfirmando(true)} disabled={!rueda.voluntarioId} className="w-full sm:w-fit">
              Armar la rueda {anio}
            </Boton>
          ) : (
            <Card className="flex flex-col gap-4 border-2 border-tinta">
              <div>
                <h2 className="text-h3 font-extrabold">¿Armamos la rueda?</h2>
                <p className="mt-1 text-body">
                  Se crean {rueda.colectas.length} colectas, una por cumple. Después ya no se puede cambiar el orden ni
                  quién recauda cada una.
                </p>
              </div>
              <div className="flex flex-wrap gap-3">
                <Boton onClick={() => void confirmarArmado()} disabled={armando}>
                  {armando ? 'Armando…' : 'Sí, armar la rueda'}
                </Boton>
                <Boton variante="secundario" onClick={() => setConfirmando(false)} disabled={armando}>
                  Cancelar
                </Boton>
              </div>
            </Card>
          )}
        </div>
      )}

      {rueda && armada && <VoluntariosDeLaRueda rueda={rueda} onCambio={() => setVersion((v) => v + 1)} />}

      {armada && (
        <Link
          to="/colectas"
          onClick={() => anio && sessionStorage.setItem('cicloColectas', String(anio))}
          className="flex min-h-11 w-fit items-center gap-1.5 rounded-full bg-tinta px-5 font-bold text-white hover:bg-tinta-hover"
        >
          Ver las colectas
          <ArrowRight size={16} aria-hidden />
        </Link>
      )}
    </section>
  )
}

function fechaLarga(iso: string): string {
  const [a, m, d] = iso.split('-').map(Number)
  return new Date(a, m - 1, d).toLocaleDateString('es-AR', { day: 'numeric', month: 'long' })
}

function fechaPartes(iso: string): { dia: number; mes: string } {
  const [a, m, d] = iso.split('-').map(Number)
  const mes = new Date(a, m - 1, d).toLocaleDateString('es-AR', { month: 'short' }).replace('.', '')
  return { dia: d, mes }
}

/**
 * Un cumple de la rueda: tarjeta con el color del cumpleañero, unida a la siguiente
 * por una línea (la rueda avanza de un cumple al otro).
 */
const ETIQUETA_ROL = { TITULAR: 'Voluntario titular', SUPLENTE: 'Voluntario suplente' } as const

function FilaColecta({
  colecta: c,
  ultima,
  roles,
  voluntarioNombre,
}: {
  colecta: ColectaDeLaRueda
  ultima: boolean
  roles: Record<string, 'TITULAR' | 'SUPLENTE'>
  voluntarioNombre: string
}) {
  const rolFamilia = roles[c.padreId]
  const rolRecaudador = c.recaudadorId ? roles[c.recaudadorId] : undefined
  const color = colorCumpleanero(c.orden)
  const { dia, mes } = fechaPartes(c.fechaCumpleanos)
  return (
    <li className="relative flex gap-3 pb-4 last:pb-0 sm:gap-4">
      {!ultima && (
        <span
          aria-hidden
          className="absolute top-10 bottom-0 left-5 w-0.5 sm:top-12 sm:left-6 -translate-x-1/2 border-l-2 border-dashed border-borde"
        />
      )}
      <span
        className={`relative z-10 flex size-10 shrink-0 sm:size-12 items-center justify-center rounded-full text-lead font-extrabold text-tinta shadow-sutil ring-4 ring-superficie ${color.bg}`}
      >
        {c.orden}
      </span>

      <article
        className={`flex min-w-0 flex-1 flex-col gap-3 rounded-card border-l-8 p-4 ${color.borde}`}
        style={{ background: `color-mix(in srgb, var(--color-confeti-${color.nombre}) 16%, var(--color-superficie))` }}
      >
        <div className="flex items-start justify-between gap-3">
          <div className="min-w-0">
            <h3 className="text-lead font-extrabold">{c.beneficiarioNombre}</h3>
            <p className="flex flex-wrap items-center gap-x-2 gap-y-1 text-caption text-texto-suave">
              <span>
                Familia <span className="font-bold text-tinta">{c.padreNombre}</span>
              </span>
              {rolFamilia && (
                <span className="rounded-full bg-superficie px-2 py-0.5 font-bold text-tinta">
                  {ETIQUETA_ROL[rolFamilia]}
                </span>
              )}
            </p>
          </div>
          <p
            className="flex shrink-0 flex-col items-center rounded-control bg-superficie px-3 py-1 leading-none shadow-sutil"
            aria-label={fechaLarga(c.fechaCumpleanos)}
          >
            <span className="text-h3 font-extrabold">{dia}</span>
            <span className="text-caption font-bold text-texto-suave uppercase">{mes}</span>
          </p>
        </div>

        <div className="flex flex-wrap items-center gap-2 rounded-control bg-superficie/80 px-3 py-2">
          <p className="flex min-w-0 items-start gap-2 text-body">
            <HandCoins size={18} className="mt-0.5 shrink-0" aria-hidden />
            <span>
              Recauda <strong>{c.recaudadorNombre ?? 'sin elegir'}</strong>
            </span>
          </p>
          {c.esPrimeraVoluntaria && (
            <span className="rounded-full bg-confeti-lila/50 px-2.5 py-0.5 text-caption font-bold">
              {rolRecaudador ? ETIQUETA_ROL[rolRecaudador] : 'Voluntario elegido por la organización'}
            </span>
          )}
          {c.turnoCedido && (
            <span className="rounded-full bg-confeti-turquesa/50 px-2.5 py-0.5 text-caption font-bold">
              Rotación justa · en lugar de {voluntarioNombre}
            </span>
          )}
        </div>
      </article>
    </li>
  )
}
