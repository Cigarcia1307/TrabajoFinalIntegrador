import { useEffect, useState, type ReactNode } from 'react'
import { Card, EncabezadoPagina } from '../../../components/ui'
import { estaCongelado, listarCiclos, listarColectas, obtenerUsuarioActual } from '../../../services'
import type { Colecta } from '../../../types/api'
import { PanelRecaudador } from '../components/PanelRecaudador'
import { TarjetaMiAporte } from '../components/TarjetaMiAporte'

interface Datos {
  /** Colectas abiertas que recauda el usuario. */
  recaudoAbiertas: Colecta[]
  /** Colectas cerradas que recaudó. */
  recaudoCerradas: Colecta[]
  /** Abiertas con el monto ya fijado: es momento de transferir. */
  ahora: Colecta[]
  /** Abiertas con el monto estimado: los cumples que vienen. */
  proximos: Colecta[]
  /** Cerradas, de la más reciente a la más vieja. */
  cerradas: Colecta[]
}

const porOrden = (a: Colecta, b: Colecta) => a.ordenEnLaRueda - b.ordenEnLaRueda

async function cargar(): Promise<Datos> {
  const [usuario, ciclos] = await Promise.all([obtenerUsuarioActual(), listarCiclos()])
  const activo = ciclos.find((c) => c.activo)
  const vacio = { recaudoAbiertas: [], recaudoCerradas: [], ahora: [], proximos: [], cerradas: [] }
  if (!activo) return vacio
  const colectas = [...(await listarColectas(activo.anio))].sort(porOrden)
  const abiertas = colectas.filter((c) => c.estadoColecta === 'en_recaudacion')
  const cerradas = colectas.filter((c) => c.estadoColecta === 'cerrada').reverse()
  const recaudo = (c: Colecta) => c.recaudadorId === usuario.id
  return {
    recaudoAbiertas: abiertas.filter(recaudo),
    recaudoCerradas: cerradas.filter(recaudo),
    ahora: abiertas.filter((c) => estaCongelado(c.montoIndividualPesos)),
    proximos: abiertas.filter((c) => !estaCongelado(c.montoIndividualPesos)),
    cerradas,
  }
}

/**
 * "Mis aportes" (ruta /aportes).
 * - Arriba, las colectas abiertas que recauda el usuario.
 * - Ahora: su aporte en las colectas con el monto ya fijado (para transferir).
 * - Próximos: los cumples que vienen, con el monto estimado.
 * - Al final, plegadas, las colectas cerradas: su aporte en cada una y las que recaudó.
 */
export function MisAportesPage() {
  const [datos, setDatos] = useState<Datos | null>(null)
  const [error, setError] = useState<string | null>(null)

  useEffect(() => {
    let vigente = true
    cargar()
      .then((d) => vigente && setDatos(d))
      .catch(() => vigente && setError('No pudimos cargar las colectas.'))
    return () => {
      vigente = false
    }
  }, [])

  const sinNadaAbierto = datos !== null && datos.ahora.length === 0 && datos.proximos.length === 0

  return (
    <div className="flex flex-col gap-10">
      <EncabezadoPagina
        color="coral"
        etiqueta="Pequeños aportes, grandes alegrías"
        titulo="Mis aportes"
        descripcion="Lo que te toca transferir ahora, los cumples que vienen y tu historial."
      />

      {error && <Card className="border-2 border-error text-error">{error}</Card>}

      {datos && datos.recaudoAbiertas.length > 0 && (
        <Seccion id="recaudas" titulo="Colectas que recaudás" bajada="Registrá los pagos a medida que te transfieren.">
          <div className="flex flex-col gap-6">
            {datos.recaudoAbiertas.map((c) => (
              <PanelRecaudador key={c.id} colectaId={c.id} />
            ))}
          </div>
        </Seccion>
      )}

      {datos && datos.ahora.length > 0 && (
        <Seccion id="ahora" titulo="Ahora" bajada="El monto ya está fijo: es momento de transferir.">
          <Grilla colectas={datos.ahora} />
        </Seccion>
      )}

      {datos && datos.proximos.length > 0 && (
        <Seccion
          id="proximos"
          titulo="Próximos"
          bajada="Monto estimado: se fija el día hábil anterior a cada cumple. Ya podés avisar si participás."
        >
          <Grilla colectas={datos.proximos} />
        </Seccion>
      )}

      {sinNadaAbierto && (
        <Card>
          <p className="font-bold">No hay colectas en curso</p>
          <p className="text-texto-suave">Cuando se acerque el próximo cumple, la vas a ver acá.</p>
        </Card>
      )}

      {datos && (datos.cerradas.length > 0 || datos.recaudoCerradas.length > 0) && (
        <section aria-label="Colectas cerradas" className="flex flex-col gap-3">
          {datos.cerradas.length > 0 && (
            <Plegable titulo={`Tus aportes en colectas cerradas (${datos.cerradas.length})`}>
              <Grilla colectas={datos.cerradas} />
            </Plegable>
          )}
          {datos.recaudoCerradas.length > 0 && (
            <Plegable titulo={`Colectas que recaudaste (${datos.recaudoCerradas.length})`}>
              <div className="flex flex-col gap-6">
                {datos.recaudoCerradas.map((c) => (
                  <PanelRecaudador key={c.id} colectaId={c.id} />
                ))}
              </div>
            </Plegable>
          )}
        </section>
      )}
    </div>
  )
}

function Seccion({
  id,
  titulo,
  bajada,
  children,
}: {
  id: string
  titulo: string
  bajada: string
  children: ReactNode
}) {
  return (
    <section aria-labelledby={`titulo-${id}`} className="flex flex-col gap-4">
      <div>
        <h2 id={`titulo-${id}`} className="text-h2 font-extrabold">
          {titulo}
        </h2>
        <p className="text-body text-texto-suave">{bajada}</p>
      </div>
      {children}
    </section>
  )
}

function Grilla({ colectas }: { colectas: Colecta[] }) {
  return (
    <div className="grid gap-6 xl:grid-cols-2">
      {colectas.map((c) => (
        <TarjetaMiAporte key={c.id} colectaId={c.id} />
      ))}
    </div>
  )
}

function Plegable({ titulo, children }: { titulo: string; children: ReactNode }) {
  return (
    <details className="group rounded-card bg-superficie shadow-sutil">
      <summary className="flex min-h-14 cursor-pointer list-none items-center justify-between gap-3 px-5 font-extrabold [&::-webkit-details-marker]:hidden">
        {titulo}
        <span aria-hidden className="text-h3 leading-none transition-transform group-open:rotate-45">
          +
        </span>
      </summary>
      <div className="px-5 pb-5">{children}</div>
    </details>
  )
}
