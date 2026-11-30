import { useNavigate } from 'react-router'
import { LogoRueda } from '../../../components/marca/LogoRueda'
import { Boton, Card } from '../../../components/ui'

export function BienvenidaPage() {
  const navigate = useNavigate()

  return (
    <main className="relative isolate flex min-h-dvh flex-col items-center justify-center overflow-hidden bg-crema px-5 py-10">

      {/* Círculos decorativos */}
      <div
        aria-hidden="true"
        className="pointer-events-none absolute inset-0 -z-10 overflow-hidden"
      >
        <div className="absolute -left-24 -top-24 h-72 w-72 rounded-full bg-confeti-mostaza/45" />

        <div className="absolute -right-20 top-10 h-56 w-56 rounded-full bg-confeti-lila/40" />

        <div className="absolute -bottom-24 -right-20 h-80 w-80 rounded-full bg-confeti-turquesa/30" />

        <div className="absolute -left-16 bottom-12 h-48 w-48 rounded-full bg-confeti-coral/35" />

        <div className="absolute left-[18%] top-[30%] h-5 w-5 rounded-full bg-confeti-cielo" />

        <div className="absolute right-[16%] top-[38%] h-4 w-4 rounded-full bg-confeti-mostaza" />

        <div className="absolute bottom-[15%] left-[24%] h-5 w-5 rounded-full bg-confeti-lila" />

        <div className="absolute right-[12%] bottom-[28%] h-3 w-3 rounded-full bg-confeti-coral" />
      </div>

      {/* Contenido principal */}
      <div className="flex w-full max-w-md flex-col items-center gap-6">

        <LogoRueda />

        <Card className="w-full shadow-elevado">
          <div className="flex flex-col gap-6 p-2 sm:p-4">

            {/* Bienvenida */}
            <div className="flex flex-col gap-3 text-center">

              <p className="text-caption font-bold uppercase tracking-widest text-texto-suave">
                Celebremos juntos
              </p>

              <h1 className="text-h1 font-extrabold text-tinta">
                ¡Bienvenido!
              </h1>

              <p className="text-body text-texto-suave">
                Cada cumpleaños, una alegría compartida.
                Organizá las colectas de tu grupo de manera
                simple y transparente.
              </p>

            </div>

            {/* Acciones principales */}
            <div className="flex flex-col gap-3">

              <Boton
                variante="primario"
                anchoCompleto
                className="min-h-20 justify-start rounded-card py-3"
                onClick={() => navigate('/crear-grupo')}
              >
                <span className="flex h-11 w-11 shrink-0 items-center justify-center rounded-full bg-confeti-mostaza text-tinta">
                  <svg
                    aria-hidden="true"
                    viewBox="0 0 24 24"
                    className="h-6 w-6"
                    fill="none"
                    stroke="currentColor"
                    strokeWidth="2"
                    strokeLinecap="round"
                  >
                    <path d="M12 5v14M5 12h14" />
                  </svg>
                </span>

                <span className="flex flex-col items-start text-left">
                  <span className="text-lead">
                    Crear un grupo
                  </span>

                  <span className="text-caption font-normal">
                    Organizá una nueva rueda
                  </span>
                </span>
              </Boton>

              <Boton
                variante="secundario"
                anchoCompleto
                className="min-h-20 justify-start rounded-card py-3"
                onClick={() => navigate('/ingresar-grupo')}
              >
                <span className="flex h-11 w-11 shrink-0 items-center justify-center rounded-full bg-confeti-lila text-tinta">
                  <svg
                    aria-hidden="true"
                    viewBox="0 0 24 24"
                    className="h-6 w-6"
                    fill="none"
                    stroke="currentColor"
                    strokeWidth="1.8"
                    strokeLinecap="round"
                    strokeLinejoin="round"
                  >
                    <rect x="3" y="5" width="18" height="14" rx="2" />
                    <path d="m3 7 9 6 9-6" />
                  </svg>
                </span>

                <span className="flex flex-col items-start text-left">
                  <span className="text-lead">
                    Tengo una invitación
                  </span>

                  <span className="text-caption font-normal text-texto-suave">
                    Sumate a tu grupo
                  </span>
                </span>
              </Boton>

            </div>

            {/* Acceso a una cuenta existente */}
            <div className="flex flex-col items-center gap-1 border-t border-borde pt-4">

              <p className="text-caption text-texto-suave">
                ¿Ya tenés una cuenta?
              </p>

              <Boton
                variante="texto"
                onClick={() => navigate('/login')}
              >
                Iniciar sesión
              </Boton>

            </div>

          </div>
        </Card>

        {/* Detalle de marca */}
        <div className="flex items-center gap-2" aria-hidden="true">
          <span className="h-3 w-3 rounded-full bg-confeti-mostaza" />
          <span className="h-3 w-3 rounded-full bg-confeti-turquesa" />
          <span className="h-3 w-3 rounded-full bg-confeti-coral" />
          <span className="h-3 w-3 rounded-full bg-confeti-lila" />
          <span className="h-3 w-3 rounded-full bg-confeti-cielo" />
        </div>

        <p className="text-center text-caption font-semibold text-texto-suave">
          Pequeños aportes, grandes alegrías.
        </p>

      </div>
    </main>
  )
}