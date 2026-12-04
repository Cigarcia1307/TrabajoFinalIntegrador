
import { useNavigate } from 'react-router'
import { useEffect, useState } from 'react'
import { obtenerUsuarioActual } from '../../../services/auth'
import {
  ArrowRight,
  Cake,
  Gift,
  HandHeart,
  Heart,
  UserRound,
} from 'lucide-react'
import { LogoRueda } from '../../../components/marca/LogoRueda'
import { PrimerosPasos } from '../components/PrimerosPasos'
import { AvisoPedidos } from '../components/AvisoPedidos'
import { AvisosFamilia } from '../components/AvisosFamilia'
import { AvisoPrecios } from '../components/AvisoPrecios'

export function InicioPage() {
  const navigate = useNavigate()
  const [nombre, setNombre] = useState('')

  useEffect(() => {
    obtenerUsuarioActual()
        .then((usuario) => setNombre(usuario.nombre))
        .catch((error) => {
          console.error('No se pudo cargar el usuario:', error)
        })
  }, [])

  const secciones = [
    {
      titulo: 'Mis hijos',
      descripcion: 'Registrá a tus hijos y sus fechas de cumpleaños.',
      Icono: Cake,
      ruta: '/mis-hijos',
      boton: 'Registrar o consultar',
      fondoIcono: 'bg-confeti-coral',
      colorIcono: 'text-tinta',
    },
    {
      titulo: 'Mis datos',
      descripcion: 'Consultá o modificá tus datos, teléfono y CBU o alias.',
      Icono: UserRound,
      ruta: '/mis-datos',
      boton: 'Ver mis datos',
      fondoIcono: 'bg-confeti-turquesa',
      colorIcono: 'text-tinta',
    },
    {
      titulo: 'Mis aportes',
      descripcion: 'Consultá tus aportes y pagos de cumpleaños.',
      Icono: Gift,
      ruta: '/aportes',
      boton: 'Ver mis aportes',
      fondoIcono: 'bg-confeti-mostaza',
      colorIcono: 'text-pendiente',
    },
    {
      titulo: 'Quiero ser voluntario',
      descripcion: 'Recaudá la primera colecta del año, la que no tiene un cumple anterior.',
      Icono: HandHeart,
      ruta: '/voluntarios',
      boton: 'Quiero participar',
      fondoIcono: 'bg-confeti-lila',
      colorIcono: 'text-tinta',
    },
  ]

  return (
      <div className="mx-auto flex w-full max-w-6xl flex-col gap-8 p-4 md:p-8">

        {/* Pedidos que esperan al organizador: lo primero que ve al entrar */}
        <AvisoPedidos />
        <AvisoPrecios />
        <AvisosFamilia />

        {/* Bienvenida */}
        <section className="relative overflow-hidden rounded-panel bg-confeti-mostaza/55 p-7 md:p-10">

          <div
              aria-hidden="true"
              className="absolute -right-12 -top-12 h-48 w-48 rounded-full bg-confeti-coral"
          />

          <div
              aria-hidden="true"
              className="absolute -bottom-16 right-28 h-36 w-36 rounded-full bg-confeti-turquesa"
          />

          <div className="relative flex flex-col items-center gap-8 md:flex-row md:gap-10">

            {/* Texto de bienvenida */}
            <div className="flex-1">
              <div className="mb-5 flex items-center gap-3">
              <span className="flex h-11 w-11 items-center justify-center rounded-2xl bg-white text-tinta shadow-sutil">
                <Heart size={23} />
              </span>

                <span className="text-caption font-bold tracking-wider text-tinta">
                NUESTRA RUEDA DE CUMPLEAÑOS
              </span>
              </div>

              <h1 className="mb-4 text-h1 font-bold text-tinta md:text-h1">
                {nombre ? `¡Hola, ${nombre}!` : '¡Bienvenido a ColectaApp!'}
              </h1>

              <p className="mb-4 text-lead font-semibold text-tinta">
                ¡Qué bueno que seas parte de nuestra rueda!
              </p>

              <p className="max-w-2xl leading-relaxed text-tinta">
                En ColectaApp, las familias nos organizamos para que
                cada chico reciba su regalo cuando llegue su cumpleaños.
                Entre todos hacemos que la rueda siga girando y que
                nadie se quede afuera.
              </p>

              <div className="mt-6 flex items-center gap-2 text-body font-medium text-tinta">
                <Heart size={16} />
                Cada cumpleaños cuenta
              </div>
            </div>

            {/* Logo original de ColectaApp */}
            <div className="flex shrink-0 items-center justify-center">
              <div className="flex h-36 w-36 items-center justify-center rounded-full border border-white bg-white/70 shadow-sutil md:h-44 md:w-44">
                <div className="scale-[3]">
                  <LogoRueda conNombre={false} />
                </div>
              </div>
            </div>
          </div>
        </section>

        {/* Guía para quien recién llega: desaparece cuando completa todo */}
        <PrimerosPasos />

        {/* Secciones principales */}
        <section>
          <h2 className="mb-2 text-h2 font-bold text-tinta">
            Mi participación
          </h2>

          <p className="mb-6 text-texto-suave">
            Elegí qué querés hacer para participar en nuestra rueda.
          </p>

          <div className="grid grid-cols-1 gap-5 md:grid-cols-2">
            {secciones.map((seccion) => (
                <article
                    key={seccion.titulo}
                    className="flex flex-col rounded-2xl border border-borde bg-white p-6 shadow-sutil transition-all hover:border-tinta hover:shadow-elevado"
                >
                  <div
                      className={`mb-4 flex h-12 w-12 items-center justify-center rounded-2xl ${seccion.fondoIcono}`}
                  >
                    <seccion.Icono
                        size={25}
                        className={seccion.colorIcono}
                        aria-hidden="true"
                    />
                  </div>

                  <h3 className="mb-2 text-h3 font-bold text-tinta">
                    {seccion.titulo}
                  </h3>

                  <p className="mb-6 flex-1 text-body leading-relaxed text-texto-suave">
                    {seccion.descripcion}
                  </p>

                  <button
                      type="button"
                      onClick={() => navigate(seccion.ruta)}
                      className="flex w-fit items-center gap-2 rounded-full bg-tinta px-5 py-3 font-bold text-white transition-colors hover:bg-tinta-hover"
                  >
                    {seccion.boton}
                    <ArrowRight size={17} aria-hidden="true" />
                  </button>
                </article>
            ))}
          </div>
        </section>
      </div>
  )
}
