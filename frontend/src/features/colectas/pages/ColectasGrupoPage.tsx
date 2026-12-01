import { useEffect, useState } from 'react'
import { Link, useParams } from 'react-router'
import { Card, PillEstado } from '../../../components/ui'
import { formatearARS, formatearFechaLarga } from '../../../lib/formato'
import {
  listarColectasDeGrupo,
  listarHistorialColectasDeGrupo,
  obtenerCicloActivoDeGrupo,
  listarParticipantesGrupo,
} from '../../../services'
import type { Colecta } from '../../../types/api'
import type { ParticipanteGrupo } from '../../../services/grupos'

interface Datos {
  ciclo: string | null
  colectas: Colecta[]
  historial: Colecta[]
  participantes: ParticipanteGrupo[]
  errorCiclo: string
}

export function ColectasGrupoPage() {
  const { grupoId } = useParams<{ grupoId: string }>()
  const [datos, setDatos] = useState<Datos | null>(null)
  const [cargando, setCargando] = useState(true)
  const [error, setError] = useState<string | null>(null)

  useEffect(() => {
    let vigente = true
    async function cargar() {
      try {
        if (!grupoId) throw new Error('No encontramos el grupo.')
        const [participantes, historial] = await Promise.all([
          listarParticipantesGrupo(grupoId),
          listarHistorialColectasDeGrupo(grupoId),
        ])
        let ciclo: string | null = null
        let colectas: Colecta[] = []
        let errorCiclo = ''
        try {
          const cicloActivo = await obtenerCicloActivoDeGrupo(grupoId)
          ciclo = cicloActivo.id
          colectas = await listarColectasDeGrupo(grupoId, cicloActivo.id)
        } catch (e) {
          errorCiclo = e instanceof Error
            ? e.message
            : 'No se pudo cargar el ciclo actual.'
        }
        if (vigente) setDatos({ ciclo, colectas, historial, participantes, errorCiclo })
      } catch (e) {
        if (vigente) {
          setError(e instanceof Error ? e.message : 'No se pudieron cargar los cumpleaños.')
        }
      } finally {
        if (vigente) setCargando(false)
      }
    }
    void cargar()
    return () => {
      vigente = false
    }
  }, [grupoId])

  const nombreDe = (id: string) => {
    const participante = datos?.participantes.find((p) => p.id === id)
    return participante ? `${participante.nombre} ${participante.apellido}` : 'Sin asignar'
  }

  return (
    <main className="min-h-dvh bg-crema px-5 py-8">
      <div className="mx-auto flex w-full max-w-4xl flex-col gap-6">
        <Link to={grupoId ? `/grupos/${grupoId}` : '/mis-grupos'} className="w-fit font-bold text-tinta hover:underline">
          Volver al grupo
        </Link>
        <header>
          <h1 className="text-h1 font-extrabold">Cumpleaños del grupo</h1>
          <p className="text-texto-suave">La rueda y las colectas de este ciclo.</p>
        </header>

        {cargando && <Card role="status" aria-busy="true">Cargando cumpleaños…</Card>}
        {error && <Card className="border-2 border-error text-error">{error}</Card>}
        {!cargando && !error && datos?.errorCiclo && (
          <Card className="border-2 border-error text-error">
            {datos.errorCiclo}
          </Card>
        )}
        {!cargando && !error && datos && datos.ciclo && datos.colectas.length === 0 && (
          <Card>
            <p className="font-bold">Todavía no hay cumpleaños en la rueda.</p>
            <p className="mt-1 text-texto-suave">
              La rueda se genera al quedar definido el índice del ciclo y haber al menos dos familias.
            </p>
          </Card>
        )}
        {!cargando && !error && datos && datos.colectas.length > 0 && (
          <ol className="flex flex-col gap-4">
            {datos.colectas.map((colecta) => (
              <li key={colecta.id}>
                <Card className="flex flex-col gap-4 sm:flex-row sm:items-center sm:justify-between">
                  <div>
                    <p className="text-caption text-texto-suave">
                      {colecta.ordenEnLaRueda}. cumpleaños · {formatearFechaLarga(colecta.fechaCumpleanos)}
                    </p>
                    <h2 className="text-h3 font-extrabold">Cumple de {colecta.beneficiarioNombre}</h2>
                    <p className="text-caption text-texto-suave">
                      Recauda {nombreDe(colecta.recaudadorId)}
                    </p>
                    <p className="mt-1 font-semibold">
                      {colecta.montoIndividualPesos > 0
                        ? `${formatearARS(colecta.montoIndividualPesos)} por familia`
                        : 'Monto pendiente de congelamiento'}
                    </p>
                  </div>
                  <div className="flex flex-col items-start gap-3 sm:items-end">
                    <PillEstado
                      estado={colecta.estadoColecta === 'cerrada' ? 'pagado' : 'pendiente'}
                      etiqueta={colecta.estadoColecta === 'cerrada' ? 'Cerrada' : 'En recaudación'}
                    />
                    {grupoId && (
                      <Link
                        to={`/grupos/${grupoId}/aportes`}
                        className="font-bold text-tinta underline underline-offset-2"
                      >
                        Ver aportes y pagos
                      </Link>
                    )}
                  </div>
                </Card>
              </li>
            ))}
          </ol>
        )}
        {!cargando && !error && datos && (
          <section className="flex flex-col gap-4">
            <header>
              <h2 className="text-h2 font-extrabold">Colectas pasadas</h2>
              <p className="text-texto-suave">
                Consultá el estado de pago de cada familia en ciclos anteriores o cumpleaños ya realizados.
              </p>
            </header>
            {datos.historial.length === 0 ? (
              <Card>
                <p className="font-bold">Todavía no hay colectas pasadas vinculadas a este grupo.</p>
              </Card>
            ) : (
              <ol className="flex flex-col gap-4">
                {datos.historial.map((colecta) => (
                  <li key={colecta.id}>
                    <Card className="flex flex-col gap-4 sm:flex-row sm:items-center sm:justify-between">
                      <div>
                        <p className="text-caption text-texto-suave">
                          {formatearFechaLarga(colecta.fechaCumpleanos)}
                          {colecta.cicloLectivo ? ` · ciclo ${colecta.cicloLectivo}` : ''}
                        </p>
                        <h3 className="text-h3 font-extrabold">
                          Cumple de {colecta.beneficiarioNombre}
                        </h3>
                        <p className="text-caption text-texto-suave">
                          Recaudó {nombreDe(colecta.recaudadorId)}
                        </p>
                      </div>
                      {colecta.cicloLectivoId ? (
                        <Link
                          to={`/grupos/${grupoId}/ciclos/${colecta.cicloLectivoId}/colectas/${colecta.id}/aportes`}
                          className="font-bold text-tinta underline underline-offset-2"
                        >
                          Ver pagos de esta colecta
                        </Link>
                      ) : (
                        <p className="text-caption text-texto-suave">
                          Esta colecta todavía no está vinculada a un ciclo del grupo.
                        </p>
                      )}
                    </Card>
                  </li>
                ))}
              </ol>
            )}
          </section>
        )}
      </div>
    </main>
  )
}
