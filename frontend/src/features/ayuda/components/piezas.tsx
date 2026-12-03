import type { LucideIcon } from 'lucide-react'
import type { ColorConfeti, Rol } from '../contenido'
import { FONDO, ICONO_ROL } from '../estilos'

export function Chip({ icono: Icono, color, tamano = 'md' }: { icono: LucideIcon; color: ColorConfeti; tamano?: 'md' | 'lg' }) {
  const caja = tamano === 'lg' ? 'size-14 rounded-2xl' : 'size-11 rounded-xl'
  return (
    <span className={`flex shrink-0 items-center justify-center text-tinta ${caja} ${FONDO[color]}`}>
      <Icono size={tamano === 'lg' ? 28 : 22} aria-hidden />
    </span>
  )
}

/** Tarjeta de un rol: quién es, por qué existe y qué hace. */
export function TarjetaRol({ rol, compacta = false }: { rol: Rol; compacta?: boolean }) {
  return (
    <article className="flex h-full flex-col gap-3 rounded-card bg-superficie p-5 shadow-sutil">
      <div className="flex items-center gap-3">
        <Chip icono={ICONO_ROL[rol.id]} color={rol.color} />
        <h3 className="text-lead font-extrabold text-tinta">{rol.nombre}</h3>
      </div>
      <p className="text-body text-tinta">{rol.quien}</p>
      {!compacta && (
        <>
          <p className="text-caption text-texto-suave">
            <span className="font-bold text-tinta">¿Por qué existe? </span>
            {rol.porQue}
          </p>
          <ul className="flex list-disc flex-col gap-1 pl-5 text-caption text-texto-suave marker:text-tinta">
            {rol.hace.map((tarea) => (
              <li key={tarea}>{tarea}</li>
            ))}
          </ul>
        </>
      )}
    </article>
  )
}
