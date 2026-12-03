import { CalendarHeart, ClipboardList, HandCoins, HandHeart, RefreshCw, Scale, Users } from 'lucide-react'
import type { LucideIcon } from 'lucide-react'
import type { ColorConfeti, Rol } from './contenido'

/** Clases de fondo por color (escritas completas para que Tailwind las genere). */
export const FONDO: Record<ColorConfeti, string> = {
  mostaza: 'bg-confeti-mostaza',
  turquesa: 'bg-confeti-turquesa',
  coral: 'bg-confeti-coral',
  lila: 'bg-confeti-lila',
  cielo: 'bg-confeti-cielo',
}

export const ICONO_ROL: Record<Rol['id'], LucideIcon> = {
  familia: Users,
  recaudadora: HandCoins,
  voluntaria: HandHeart,
  organizadora: ClipboardList,
}

export const ICONO_IDEA: LucideIcon[] = [CalendarHeart, Scale, RefreshCw]
