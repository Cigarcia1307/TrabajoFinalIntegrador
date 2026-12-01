import { useEffect, useState } from 'react'
import { useParams } from 'react-router'
import { Card } from '../../../components/ui'
import {
  listarCiclos,
  listarColectas,
  listarColectasDeGrupo,
  obtenerCicloActivoDeGrupo,
  obtenerMiMembresiaGrupo,
  obtenerUsuarioActual,
} from '../../../services'
import type { Colecta } from '../../../types/api'
import { PanelRecaudador } from '../components/PanelRecaudador'
import { TarjetaMiAporte } from '../components/TarjetaMiAporte'

interface Datos {
  enCurso: Colecta[]
  recaudo: Colecta[]
  cicloLectivoId?: string
  esMiembroActivo?: boolean
}

async function cargar(grupoId?: string): Promise<Datos> {
  if (grupoId) {
    const [usuario, ciclo, membresia] = await Promise.all([
      obtenerUsuarioActual(),
      obtenerCicloActivoDeGrupo(grupoId),
      obtenerMiMembresiaGrupo(grupoId),
    ])
    const colectas = await listarColectasDeGrupo(grupoId, ciclo.id)
    const enCurso = colectas.filter((c) => c.estadoColecta === 'en_recaudacion')
    return {
      cicloLectivoId: ciclo.id,
      esMiembroActivo: membresia.activo,
      enCurso,
      recaudo: colectas
        .filter((c) => c.recaudadorId === usuario.id)
        .sort((a, b) => a.ordenEnLaRueda - b.ordenEnLaRueda),
    }
  }
  const [usuario, ciclos] = await Promise.all([
    obtenerUsuarioActual(),
    listarCiclos(),
  ])
  const activo = ciclos.find((c) => c.activo && !c.grupoId)
  if (!activo) return { enCurso: [], recaudo: [] }
  const colectas = await listarColectas(activo.anio)
  const enCurso = colectas.filter((c) => c.estadoColecta === 'en_recaudacion')
  return {
    enCurso,
    recaudo: colectas
      .filter((c) => c.recaudadorId === usuario.id)
      .sort((a, b) => a.ordenEnLaRueda - b.ordenEnLaRueda),
  }
}

/**
 * "Mis aportes" (ruta /aportes) — Issue #3.
 * Arriba, las colectas que el usuario recauda (vista del recaudador);
 * abajo, su propio aporte en cada colecta en curso (vista del participante).
 */
export function MisAportesPage() {
  const { grupoId } = useParams<{ grupoId: string }>()
  return <ContenidoAportes key={grupoId ?? 'legado'} grupoId={grupoId} />
}

function ContenidoAportes({ grupoId }: { grupoId?: string }) {
  const [datos, setDatos] = useState<Datos | null>(null)
  const [error, setError] = useState<string | null>(null)
  const [cargando, setCargando] = useState(true)

  useEffect(() => {
    let vigente = true
    cargar(grupoId)
      .then((d) => vigente && setDatos(d))
      .catch((e: unknown) =>
        vigente &&
        setError(
          e instanceof Error ? e.message : 'No pudimos cargar las colectas.',
        ),
      )
      .finally(() => vigente && setCargando(false))
    return () => {
      vigente = false
    }
  }, [grupoId])

  return (
    <div className="flex flex-col gap-10">
      <header>
        <h1 className="text-h1 font-extrabold">Mis aportes</h1>
        <p className="text-texto-suave">Las colectas en curso y lo que te toca en cada una.</p>
      </header>

      {cargando && (
        <Card role="status" aria-busy="true">
          Cargando colectas y estados de pago…
        </Card>
      )}

      {error && <Card className="border-2 border-error text-error">{error}</Card>}

      {!cargando && !error && datos && datos.esMiembroActivo !== false && datos.recaudo.length > 0 && (
        <section aria-labelledby="titulo-recaudas" className="flex flex-col gap-4">
          <h2 id="titulo-recaudas" className="text-h2 font-extrabold">
            Colectas que recaudás
          </h2>
          <div className="flex flex-col gap-6">
            {datos.recaudo.map((c) => (
              <PanelRecaudador
                key={c.id}
                colectaId={c.id}
                contexto={
                  grupoId && datos.cicloLectivoId
                    ? { grupoId, cicloLectivoId: datos.cicloLectivoId }
                    : undefined
                }
              />
            ))}
          </div>
        </section>
      )}

      {!cargando && !error && datos && (
        <section aria-labelledby="titulo-aportes" className="flex flex-col gap-4">
          {datos.esMiembroActivo === false ? (
            <h2 id="titulo-aportes" className="text-h2 font-extrabold">
              Aportes pendientes de saldar
            </h2>
          ) : datos.recaudo.length > 0 && (
            <h2 id="titulo-aportes" className="text-h2 font-extrabold">
              Tus aportes
            </h2>
          )}
          {datos.enCurso.length === 0 ? (
            <Card>
              <p className="font-bold">
                {datos.esMiembroActivo === false
                  ? 'No tenés aportes pendientes en este grupo.'
                  : 'No hay colectas en curso'}
              </p>
              {datos.esMiembroActivo !== false && (
                <p className="text-texto-suave">Cuando se acerque el próximo cumple, la vas a ver acá.</p>
              )}
            </Card>
          ) : (
            <div className="grid gap-6 lg:grid-cols-2">
              {datos.enCurso.map((c) => (
                <TarjetaMiAporte
                  key={c.id}
                  colectaId={c.id}
                  contexto={
                    grupoId && datos.cicloLectivoId
                      ? { grupoId, cicloLectivoId: datos.cicloLectivoId }
                      : undefined
                  }
                />
              ))}
            </div>
          )}
        </section>
      )}
    </div>
  )
}
