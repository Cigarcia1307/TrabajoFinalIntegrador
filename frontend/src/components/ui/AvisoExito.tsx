import { CheckCircle2 } from 'lucide-react'

/**
 * Aviso de que algo salió bien (se guardó, se aprobó, se copió).
 * Verde y con tilde, para que se note de un vistazo que la acción funcionó.
 */
export function AvisoExito({ children, className = '' }: { children: React.ReactNode; className?: string }) {
  return (
    <div
      role="status"
      className={`flex items-center gap-3 rounded-control border border-pagado/30 bg-pagado-bg p-4 font-bold text-pagado ${className}`}
    >
      <CheckCircle2 size={22} className="shrink-0" aria-hidden />
      <p>{children}</p>
    </div>
  )
}
