
import { useEffect, useState } from 'react'
import { Link, useParams } from 'react-router'
import type { Colecta, Participante } from '../../../types/api'
import { obtenerUsuarioActual } from '../../../services/auth'
import { PagosOrganizacion } from '../components/PagosOrganizacion'
import { obtenerColecta } from '../../../services/colectas'
import { listarParticipantes } from '../../../services/participantes'
import { AvatarCumpleanero, Card, EncabezadoPagina } from '../../../components/ui'
import { formatearARS, formatearFechaLarga } from '../../../lib/formato'
import { etiquetaEstado } from '../lib/estadoColecta'

export function ColectaDetallePage() {
    const { id } = useParams<{ id: string }>()
    const [colecta, setColecta] = useState<Colecta | null>(null)
    const [nombreRecaudador, setNombreRecaudador] = useState('Sin asignar')
    const [nombrePadre, setNombrePadre] = useState('')
    const [participantes, setParticipantes] = useState<Participante[]>([])
    const [esOrganizadora, setEsOrganizadora] = useState(false)

    useEffect(() => {
        obtenerUsuarioActual()
            .then((u) => setEsOrganizadora(u.rol === 'ADMINISTRADOR'))
            .catch(() => undefined)
    }, [])
    const [cargando, setCargando] = useState(true)
    const [error, setError] = useState('')

    useEffect(() => {
        let vigente = true

        async function cargar() {
            setCargando(true)
            setError('')

            try {
                if (!id) throw new Error('Falta el ID de la colecta')

                const datos = await obtenerColecta(id)
                const participantes = await listarParticipantes()

                const recaudador = participantes.find(
                    p => p.id === datos.recaudadorId
                )

                const padre = participantes.find(p => p.id === datos.padreId)

                if (vigente) {
                    setColecta(datos)
                    setParticipantes(participantes)
                    setNombrePadre(padre ? `${padre.nombre} ${padre.apellido}` : '—')
                    setNombreRecaudador(
                        recaudador
                            ? `${recaudador.nombre} ${recaudador.apellido}`
                            : 'Sin asignar'
                    )
                }
            } catch {
                if (vigente) {
                    setError('No se pudo cargar la colecta.')
                    setColecta(null)
                }
            } finally {
                if (vigente) setCargando(false)
            }
        }

        void cargar()

        return () => {
            vigente = false
        }
    }, [id])

    return (
        <div className="mx-auto max-w-3xl space-y-6">
            <Link to="/colectas" className="text-body underline">
                Volver a colectas
            </Link>

            <EncabezadoPagina color="turquesa" etiqueta="Nuestra rueda" titulo="Detalle de la colecta" />

            {cargando && <p>Cargando colecta...</p>}

            {error && <p role="alert" className="text-error">{error}</p>}

            {!cargando && colecta && (
                <Card ordenEnLaRueda={colecta.ordenEnLaRueda} className="flex flex-col gap-6">
                    {/* Quién cumple y cuándo */}
                    <header className="flex flex-wrap items-center gap-4">
                        <AvatarCumpleanero
                            ordenEnLaRueda={colecta.ordenEnLaRueda}
                            nombre={colecta.beneficiarioNombre}
                            tamano="lg"
                            pasado={colecta.estadoColecta === 'cerrada'}
                        />
                        <div className="min-w-0 flex-1">
                            <h2 className="text-h2 font-extrabold">Cumple de {colecta.beneficiarioNombre}</h2>
                            <p className="font-bold text-texto-suave first-letter:uppercase">
                                {formatearFechaLarga(colecta.fechaCumpleanos)}
                            </p>
                        </div>
                        <span className={`rounded-full px-3 py-1 text-caption font-bold ${CLASE_ESTADO[etiquetaEstado(colecta)]}`}>
                            {etiquetaEstado(colecta)}
                        </span>
                    </header>

                    {/* Lo importante: cuánto pone cada familia */}
                    <section aria-label="Monto" className="rounded-control bg-fondo p-5">
                        {colecta.montoIndividualPesos > 0 ? (
                            <div className="flex flex-wrap items-end justify-between gap-4">
                                <div>
                                    <p className="text-caption text-texto-suave">Aporte por familia</p>
                                    <p className="text-monto font-extrabold tabular-nums">
                                        {formatearARS(colecta.montoIndividualPesos)}
                                    </p>
                                </div>
                                <div className="text-right">
                                    <p className="text-caption text-texto-suave">Objetivo de la colecta</p>
                                    <p className="text-lead font-bold tabular-nums">
                                        {formatearARS(colecta.montoTotalObjetivo)}
                                    </p>
                                </div>
                            </div>
                        ) : (
                            <div>
                                <p className="text-caption text-texto-suave">Aporte por familia</p>
                                <p className="text-lead font-bold">Se fija el día hábil anterior al cumple</p>
                                <p className="text-caption text-texto-suave">
                                    Mientras tanto, en Mis aportes ves un monto estimado con el precio de hoy.
                                </p>
                            </div>
                        )}
                    </section>

                    {/* Datos secundarios */}
                    <dl className="grid gap-3 sm:grid-cols-3">
                        <Dato titulo="Recauda" valor={nombreRecaudador} />
                        <Dato titulo="Familia del cumpleañero" valor={nombrePadre} />
                        <Dato titulo="Lugar en la rueda" valor={`${colecta.ordenEnLaRueda}.º · ciclo ${colecta.cicloLectivo}`} />
                    </dl>
                </Card>
            )}

            {!cargando && colecta && esOrganizadora && (
                <PagosOrganizacion colecta={colecta} participantes={participantes} />
            )}
        </div>
    )
}

const CLASE_ESTADO: Record<string, string> = {
    Cerrada: 'bg-no-participa-bg text-no-participa',
    Cobrándose: 'bg-pendiente-bg text-pendiente',
    Próxima: 'bg-confeti-cielo/30 text-tinta',
}

function Dato({ titulo, valor }: { titulo: string; valor: string }) {
    return (
        <div className="rounded-control border border-borde px-4 py-3">
            <dt className="text-caption text-texto-suave">{titulo}</dt>
            <dd className="font-bold">{valor}</dd>
        </div>
    )
}
