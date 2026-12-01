import { useEffect, useState } from 'react'
import { Link, useParams } from 'react-router'
import { ArrowLeft } from 'lucide-react'
import { Card } from '../../../components/ui'
import { LogoRueda } from '../../../components/marca/LogoRueda'
import {
  obtenerColectaDeGrupo,
  obtenerUsuarioActual,
} from '../../../services'
import type { Colecta, UsuarioActual } from '../../../types/api'
import { PanelRecaudador } from '../components/PanelRecaudador'
import { TarjetaMiAporte } from '../components/TarjetaMiAporte'

export function AporteColectaGrupoPage() {
  const { grupoId, cicloLectivoId, colectaId } =
    useParams<{ grupoId: string; cicloLectivoId: string; colectaId: string }>()
  const [colecta, setColecta] = useState<Colecta | null>(null)
  const [usuario, setUsuario] = useState<UsuarioActual | null>(null)
  const [error, setError] = useState('')
  const [cargando, setCargando] = useState(true)

  useEffect(() => {
    let vigente = true
    async function cargar() {
      try {
        if (!grupoId || !cicloLectivoId || !colectaId) {
          throw new Error('No encontramos la colecta.')
        }
        const [datosColecta, datosUsuario] = await Promise.all([
          obtenerColectaDeGrupo(grupoId, cicloLectivoId, colectaId),
          obtenerUsuarioActual(),
        ])
        if (vigente) {
          setColecta(datosColecta)
          setUsuario(datosUsuario)
        }
      } catch (e) {
        if (vigente) {
          setError(e instanceof Error ? e.message : 'No pudimos cargar los pagos.')
        }
      } finally {
        if (vigente) setCargando(false)
      }
    }
    void cargar()
    return () => { vigente = false }
  }, [grupoId, cicloLectivoId, colectaId])

  const contexto = grupoId && cicloLectivoId
    ? { grupoId, cicloLectivoId }
    : undefined

  return (
    <main className="min-h-dvh bg-crema px-5 py-8">
      <div className="mx-auto flex w-full max-w-5xl flex-col gap-6">
        <header className="flex items-center justify-between gap-4">
          <LogoRueda />
          <Link
            to={grupoId ? `/grupos/${grupoId}/colectas` : '/mis-grupos'}
            className="flex items-center gap-2 font-bold text-tinta hover:underline"
          >
            <ArrowLeft size={20} /> Volver a cumpleaños
          </Link>
        </header>
        <h1 className="text-h1 font-extrabold">Pagos de la colecta</h1>
        {cargando && <Card role="status" aria-busy="true">Cargando pagos…</Card>}
        {error && <Card className="border-2 border-error text-error">{error}</Card>}
        {!cargando && !error && colecta && usuario && contexto && (
          colecta.recaudadorId === usuario.id
            ? <PanelRecaudador colectaId={colecta.id} contexto={contexto} />
            : <TarjetaMiAporte colectaId={colecta.id} contexto={contexto} />
        )}
      </div>
    </main>
  )
}
