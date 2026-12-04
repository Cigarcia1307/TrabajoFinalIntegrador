
import { useEffect, useState } from 'react'
import { Link } from 'react-router'
import { Cake, CalendarDays, Users, CircleDollarSign } from 'lucide-react'
import type { Colecta, Participante } from '../../../types/api'
import { listarCiclos, listarColectas } from '../../../services/colectas'
import { listarParticipantes } from '../../../services/participantes'
import { obtenerUsuarioActual } from '../../../services/auth'
import { EncabezadoPagina } from '../../../components/ui'
import { etiquetaEstado } from '../lib/estadoColecta'

const coloresTarjetas = [
  'bg-confeti-turquesa/25',
  'bg-confeti-coral/20',
  'bg-confeti-lila/25',
  'bg-confeti-mostaza/30',
]

/**
 * El mismo tono de cada tarjeta, pero opaco, para los círculos de la rueda (van sobre la
 * línea del círculo y no tienen que dejarla ver). Mismo orden que coloresTarjetas.
 */
const tonosCirculos = [
  'color-mix(in srgb, var(--color-confeti-turquesa) 25%, var(--color-fondo))',
  'color-mix(in srgb, var(--color-confeti-coral) 20%, var(--color-fondo))',
  'color-mix(in srgb, var(--color-confeti-lila) 25%, var(--color-fondo))',
  'color-mix(in srgb, var(--color-confeti-mostaza) 30%, var(--color-fondo))',
]

export function ColectasPage() {
  const [anio, setAnio] = useState(() => {
    const cicloGuardado = sessionStorage.getItem('cicloColectas')
    const ciclo = cicloGuardado ? Number(cicloGuardado) : NaN

    return Number.isInteger(ciclo) && ciclo >= 2000 && ciclo <= 2100
        ? ciclo
        : new Date().getFullYear()
  })

  const [colectas, setColectas] = useState<Colecta[]>([])
  const [participantes, setParticipantes] = useState<Participante[]>([])
  const [cargando, setCargando] = useState(true)
  const [error, setError] = useState('')
  const [esOrganizadora, setEsOrganizadora] = useState(false)

  // Años que tienen ciclo lectivo: solo esos se pueden elegir.
  const [aniosConCiclo, setAniosConCiclo] = useState<number[]>([])

  // Sin un año elegido antes (o si el guardado no tiene ciclo), se muestra el del ciclo activo.
  useEffect(() => {
    listarCiclos()
      .then((ciclos) => {
        const anios = ciclos.map((c) => c.anio).sort((a, b) => b - a)
        setAniosConCiclo(anios)
        const activo = ciclos.filter((c) => c.activo).sort((a, b) => b.anio - a.anio)[0]
        setAnio((actual) => (anios.includes(actual) ? actual : (activo?.anio ?? anios[0] ?? actual)))
      })
      .catch(() => undefined)
  }, [])

  useEffect(() => {
    obtenerUsuarioActual()
      .then((u) => setEsOrganizadora(u.rol === 'ADMINISTRADOR'))
      .catch(() => undefined)
  }, [])

  useEffect(() => {
    sessionStorage.setItem('cicloColectas', String(anio))
  }, [anio])

  useEffect(() => {
    let vigente = true

    async function cargar() {
      setCargando(true)
      setError('')

      try {
        const [datosColectas, datosParticipantes] = await Promise.all([
          listarColectas(anio),
          listarParticipantes(),
        ])

        if (vigente) {
          setColectas(datosColectas)
          setParticipantes(datosParticipantes)
        }
      } catch {
        if (vigente) {
          setError('No se pudieron cargar las colectas.')
          setColectas([])
        }
      } finally {
        if (vigente) setCargando(false)
      }
    }

    void cargar()

    return () => {
      vigente = false
    }
  }, [anio])

  const obtenerNombreRecaudador = (id: string) => {
    if (!id) return 'Sin asignar'

    const participante = participantes.find((p) => p.id === id)

    return participante
        ? `${participante.nombre} ${participante.apellido}`
        : 'Recaudador no encontrado'
  }

  const formatearFecha = (fecha: string) => {
    if (!fecha) return 'Sin fecha'

    const partes = fecha.split('-')
    if (partes.length !== 3) return fecha

    return `${partes[2]}/${partes[1]}/${partes[0]}`
  }

  const formatearMonto = (monto: number) =>
      new Intl.NumberFormat('es-AR', {
        style: 'currency',
        currency: 'ARS',
      }).format(monto ?? 0)

  const colectasOrdenadas = [...colectas].sort(
      (a, b) => a.ordenEnLaRueda - b.ordenEnLaRueda
  )

  return (
      <section className="mx-auto flex max-w-5xl flex-col gap-7">

        {/* ENCABEZADO */}
        <EncabezadoPagina
          color="turquesa"
          etiqueta="Nuestra rueda"
          titulo="Colectas"
          descripcion="Cumpleaños y recaudadores del ciclo lectivo."
        >
          {aniosConCiclo.length > 1 ? (
            <>
              <label htmlFor="ciclo" className="mb-2 block text-body font-semibold text-tinta">
                Ciclo lectivo
              </label>
              <select
                id="ciclo"
                value={anio}
                onChange={(e) => setAnio(Number(e.target.value))}
                className="w-32 rounded-xl border border-borde-control bg-white px-4 py-3 text-tinta outline-none focus:border-tinta"
              >
                {aniosConCiclo.map((a) => (
                  <option key={a} value={a}>
                    {a}
                  </option>
                ))}
              </select>
            </>
          ) : (
            <p className="w-fit rounded-full bg-white/70 px-4 py-1.5 font-bold text-tinta">Ciclo lectivo {anio}</p>
          )}
        </EncabezadoPagina>

        {cargando && (
            <p className="text-tinta">Cargando colectas...</p>
        )}

        {error && (
            <p role="alert" className="rounded-xl bg-error-bg p-4 text-error">
              {error}
            </p>
        )}

        {!cargando && !error && colectas.length === 0 && (
            <div className="rounded-2xl border border-borde bg-confeti-mostaza/30 p-6">
              <p className="font-semibold text-tinta">
                No hay colectas registradas para {anio}.
              </p>
              <p className="mt-2 text-body text-tinta">
                {esOrganizadora
                  ? 'Todavía no armaste la rueda del año. Cuando la armes, las colectas aparecen acá.'
                  : 'Cuando la organización arme la rueda del año, las colectas aparecen acá.'}
              </p>
              {esOrganizadora && (
                <Link
                  to="/rueda"
                  className="mt-4 inline-flex min-h-11 items-center rounded-full bg-tinta px-5 font-bold text-white hover:bg-tinta-hover"
                >
                  Armar la rueda
                </Link>
              )}
            </div>
        )}

        {!cargando && !error && colectas.length > 0 && (
            <>
              {/* LISTADO */}
              <div className="flex items-center gap-3">
            <span className="flex h-11 w-11 items-center justify-center rounded-xl bg-confeti-coral/25 text-tinta">
              <CalendarDays size={22} />
            </span>

                <div>
                  <h2 className="text-h3 font-bold text-tinta">
                    Cumpleaños del ciclo
                  </h2>
                  <p className="text-body text-texto-suave">
                    {colectas.length} colecta(s) registradas en {anio}.
                  </p>
                </div>
              </div>

              <div className="grid gap-5 md:grid-cols-2">
                {colectasOrdenadas.map((colecta, indice) => (
                    <Link
                        key={colecta.id}
                        to={`/colectas/${colecta.id}`}
                        className={`group relative block overflow-hidden rounded-3xl border border-borde p-6 shadow-sutil transition-all hover:-translate-y-1 hover:border-tinta hover:shadow-elevado ${coloresTarjetas[indice % coloresTarjetas.length]} ${
                          // Las que ya pasaron quedan en gris: ya no cuentan. Al pasar el mouse recuperan el color.
                          colecta.estadoColecta === 'cerrada' ? 'opacity-70 grayscale hover:opacity-100 hover:grayscale-0' : ''
                        }`}
                    >
                      {/* Círculo decorativo */}
                      <div className="pointer-events-none absolute -right-9 -top-12 h-36 w-36 rounded-full bg-white/40" />

                      <div className="relative">
                        <div className="mb-4 flex items-start justify-between gap-3">
                          <div>
                      <span className="text-caption font-bold uppercase tracking-wide text-texto-suave">
                        Colecta #{colecta.ordenEnLaRueda}
                      </span>

                            <h3 className="mt-2 text-h2 font-bold text-tinta">
                              {colecta.beneficiarioNombre}
                            </h3>
                          </div>

                          <span className="rounded-full bg-white/80 px-3 py-1 text-caption font-semibold text-tinta">
                            {etiquetaEstado(colecta)}
                          </span>
                        </div>

                        <div className="space-y-3 text-body text-tinta">
                          <div className="flex items-center gap-2">
                            <Cake size={17} className="text-tinta" />
                            <span>
                        Cumpleaños: {formatearFecha(colecta.fechaCumpleanos)}
                      </span>
                          </div>

                          <div className="flex items-center gap-2">
                            <Users size={17} className="text-tinta" />
                            <span>
                        Recaudador: {obtenerNombreRecaudador(colecta.recaudadorId)}
                      </span>
                          </div>

                          <div className="flex items-center gap-2">
                            <CircleDollarSign size={17} className="text-tinta" />
                            <span>
                              Monto individual:{' '}
                              {colecta.montoIndividualPesos > 0
                                ? formatearMonto(colecta.montoIndividualPesos)
                                : 'se fija el día anterior al cumple'}
                            </span>
                          </div>

                          {colecta.montoTotalObjetivo > 0 && (
                            <p className="border-t border-borde pt-3 font-semibold text-tinta">
                              Objetivo: {formatearMonto(colecta.montoTotalObjetivo)}
                            </p>
                          )}
                        </div>

                        <p className="mt-4 text-body font-semibold text-tinta">
                          Ver detalle →
                        </p>
                      </div>
                    </Link>
                ))}
              </div>

              {/* RUEDA CIRCULAR */}
              <div className="rounded-3xl border border-borde bg-superficie p-5 shadow-sutil sm:p-8">
                <div className="mb-5 flex items-center gap-3">
              <span className="flex h-12 w-12 items-center justify-center rounded-2xl bg-confeti-turquesa/25 text-tinta">
                <Users size={24} />
              </span>

                  <div>
                    <h2 className="text-h3 font-bold text-tinta">
                      Nuestra rueda de cumpleaños
                    </h2>
                    <p className="text-body text-texto-suave">
                      Orden de las colectas del ciclo {anio}.
                    </p>
                  </div>
                </div>

                <div className="relative mx-auto aspect-square w-full max-w-[520px]">
                  {/* Círculo de la rueda */}
                  <div className="absolute inset-[12%] rounded-full border-[12px] border-borde bg-superficie" />

                  {/* Centro */}
                  <div className="pointer-events-none absolute left-1/2 top-1/2 z-10 flex h-24 w-24 -translate-x-1/2 -translate-y-1/2 flex-col items-center justify-center rounded-full bg-tinta text-center text-white shadow-elevado sm:h-32 sm:w-32">
                    <Cake size={25} />
                    <span className="mt-1 text-caption font-bold sm:text-body">
                  Rueda {anio}
                </span>
                  </div>

                  {colectasOrdenadas.map((colecta, indice) => {
                    const angulo =
                        (indice / colectasOrdenadas.length) * 2 * Math.PI -
                        Math.PI / 2

                    const x = 50 + 37 * Math.cos(angulo)
                    const y = 50 + 37 * Math.sin(angulo)

                    return (
                        <Link
                            key={colecta.id}
                            to={`/colectas/${colecta.id}`}
                            title={`Colecta ${colecta.ordenEnLaRueda}: ${colecta.beneficiarioNombre}`}
                            style={{
                              left: `${x}%`,
                              top: `${y}%`,
                              background: tonosCirculos[indice % tonosCirculos.length],
                            }}
                            className={`absolute z-20 flex h-[24%] w-[24%] -translate-x-1/2 -translate-y-1/2 flex-col items-center justify-center rounded-full border-4 border-white p-1 ${colecta.estadoColecta === 'cerrada' ? 'opacity-70 grayscale' : ''} text-center shadow-elevado transition-transform hover:scale-110 focus-visible:outline-2 focus-visible:outline-tinta`}
                        >
                    <span className="text-caption font-bold text-tinta">
                      #{colecta.ordenEnLaRueda}
                    </span>
                          <span className="mt-1 w-full truncate px-1 text-caption font-bold text-tinta sm:text-body">
                      {colecta.beneficiarioNombre}
                    </span>
                        </Link>
                    )
                  })}
                </div>

                <p className="mt-4 text-center text-body text-texto-suave">
                  Seleccioná un cumpleaños para ver su colecta.
                </p>
              </div>
            </>
        )}
      </section>
  )
}
