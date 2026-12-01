import { Link, useParams } from 'react-router'
import { LogoRueda } from '../../../components/marca/LogoRueda'
import { MisAportesPage } from './MisAportesPage'

export function AportesGrupoPage() {
  const { grupoId } = useParams<{ grupoId: string }>()
  return (
    <main className="min-h-dvh bg-crema px-5 py-8">
      <div className="mx-auto flex w-full max-w-5xl flex-col gap-7">
        <header className="flex items-center justify-between gap-4">
          <LogoRueda />
          <Link
            to={grupoId ? `/grupos/${grupoId}` : '/mis-grupos'}
            className="font-bold text-tinta hover:underline"
          >
            Volver al grupo
          </Link>
        </header>
        <MisAportesPage />
      </div>
    </main>
  )
}
