
import { useEffect, useState } from 'react'
import { Link } from 'react-router'
import {
    ArrowLeft,
    CheckCircle2,
    HandHeart,
    ShieldCheck,
    Users,
    X,
} from 'lucide-react'
import { listarCiclos, listarColectas } from '../../../services/colectas'
import {
    obtenerMiPostulacion,
    postularseVoluntario,
    type PostulacionVoluntario,
} from '../../../services/voluntarios'
import type { CicloLectivo } from '../../../types/api'
import { EncabezadoPagina } from '../../../components/ui'

export function VoluntariosPage() {
    const [ciclo, setCiclo] = useState<CicloLectivo | null>(null)
    const [postulacionesCerradas, setPostulacionesCerradas] = useState(false)
    const [cargando, setCargando] = useState(true)
    const [enviando, setEnviando] = useState(false)
    const [confirmando, setConfirmando] = useState(false)
    const [postulacion, setPostulacion] =
        useState<PostulacionVoluntario | null>(null)
    const [error, setError] = useState('')
    const [errorPostulacion, setErrorPostulacion] = useState('')

    useEffect(() => {
        let activo = true

        async function cargarDatos() {
            try {
                const ciclos = await listarCiclos()
                if (!activo) return

                const activos = ciclos.filter((c) => c.activo)

                if (activos.length > 1) {
                    setError(
                        'Hay más de un ciclo lectivo activo. Consultá con el administrador.'
                    )
                    return
                }

                if (activos.length === 0) return

                const cicloActivo = activos[0]
                setCiclo(cicloActivo)

                const resultado = await obtenerMiPostulacion(cicloActivo.anio)
                if (!activo) return

                setPostulacion(resultado)

                const colectasDelCiclo = await listarColectas(cicloActivo.anio)
                if (!activo) return

                setPostulacionesCerradas(colectasDelCiclo.length > 0)
            } catch (err) {
                if (activo) {
                    setError(
                        err instanceof Error
                            ? err.message
                            : 'No se pudieron consultar los datos.'
                    )
                }
            } finally {
                if (activo) setCargando(false)
            }
        }

        void cargarDatos()

        return () => {
            activo = false
        }
    }, [])

    async function confirmarPostulacion() {
        if (!ciclo || enviando || postulacion) return

        setEnviando(true)
        setErrorPostulacion('')

        try {
            const resultado = await postularseVoluntario(ciclo.anio)
            setPostulacion(resultado)
            setConfirmando(false)
        } catch (err) {
            setConfirmando(false)

            const mensaje = err instanceof Error ? err.message : ''

            if (mensaje.includes('409')) {
                setErrorPostulacion(
                    `¡Gracias por ofrecerte como voluntario! Por el momento, las postulaciones para el ciclo lectivo ${ciclo.anio} están cerradas. ¡Agradecemos tus ganas de colaborar!`
                )
            } else {
                setErrorPostulacion(
                    mensaje || 'No se pudo registrar la postulación.'
                )
            }
        } finally {
            setEnviando(false)
        }
    }

    return (
        <section className="mx-auto flex max-w-4xl flex-col gap-6">
            <Link
                to="/"
                className="flex w-fit items-center gap-2 text-body font-semibold text-tinta"
            >
                <ArrowLeft size={18} />
                Volver al inicio
            </Link>

            <EncabezadoPagina
                color="coral"
                etiqueta="Sumate a organizar"
                titulo="Quiero ser voluntario"
                descripcion="Cada año necesitamos familias que quieran colaborar con la organización de nuestra rueda de cumpleaños. ¡Tu participación hace la diferencia!"
            />

            <div className="grid gap-4 sm:grid-cols-2">
                <article className="rounded-2xl border border-borde bg-white p-6 shadow-sutil">
                    <div className="mb-4 flex h-12 w-12 items-center justify-center rounded-2xl bg-confeti-mostaza/30 text-pendiente">
                        <ShieldCheck size={25} />
                    </div>

                    <h2 className="mb-2 text-h3 font-bold text-tinta">
                        Voluntario titular
                    </h2>

                    <p className="text-body leading-relaxed text-texto-suave">
                        Es la primera persona que se ofrece para colaborar
                        en la organización de las colectas del ciclo lectivo.
                    </p>
                </article>

                <article className="rounded-2xl border border-borde bg-white p-6 shadow-sutil">
                    <div className="mb-4 flex h-12 w-12 items-center justify-center rounded-2xl bg-confeti-turquesa/25 text-tinta">
                        <Users size={25} />
                    </div>

                    <h2 className="mb-2 text-h3 font-bold text-tinta">
                        Voluntario suplente
                    </h2>

                    <p className="text-body leading-relaxed text-texto-suave">
                        Es la segunda persona que se ofrece para colaborar
                        y brindar apoyo cuando sea necesario.
                    </p>
                </article>
            </div>

            <div className="rounded-2xl border border-borde bg-white p-6 shadow-sutil">
                <h2 className="mb-3 text-h3 font-bold text-tinta">
                    Mi postulación
                </h2>

                {cargando && (
                    <p className="text-texto-suave">
                        Consultando ciclo lectivo y postulación...
                    </p>
                )}

                {error && (
                    <p
                        role="alert"
                        className="mb-4 rounded-xl bg-error-bg p-4 text-error"
                    >
                        {error}
                    </p>
                )}

                {!cargando && !ciclo && !error && (
                    <p className="text-texto-suave">
                        Todavía no hay un ciclo lectivo activo para postularse.
                    </p>
                )}

                {ciclo && (
                    <p className="mb-5 text-tinta">
                        Ciclo lectivo:{' '}
                        <strong className="text-tinta">
                            {ciclo.anio}
                        </strong>
                    </p>
                )}

                {!cargando && !error && postulacion && (
                    <div
                        role="status"
                        className="rounded-xl border border-borde bg-confeti-turquesa/25 p-5"
                    >
                        <div className="mb-2 flex items-center gap-2 text-tinta">
                            <CheckCircle2 size={24} />
                            <h3 className="font-bold">
                                ¡Ya estás registrado como voluntario!
                            </h3>
                        </div>

                        <p className="text-tinta">
                            Tu postulación es como voluntario{' '}
                            <strong>{postulacion.rol}</strong>{' '}
                            para el ciclo lectivo {postulacion.cicloLectivo}.
                        </p>
                    </div>
                )}

                {errorPostulacion && (
                    <p
                        role="alert"
                        className="mb-4 rounded-xl bg-error-bg p-4 text-error"
                    >
                        {errorPostulacion}
                    </p>
                )}

                {!cargando && ciclo && !error && postulacionesCerradas && !postulacion && (
                    <p className="mb-4 leading-relaxed text-tinta">
                        ¡Gracias por ofrecerte como voluntario! Por el momento,
                        las postulaciones para el ciclo lectivo {ciclo.anio} están cerradas.
                        ¡Agradecemos tus ganas de colaborar!
                    </p>
                )}

                {!cargando && ciclo && !error && !errorPostulacion && !postulacionesCerradas && !postulacion && (
                    <>
                        <p className="mb-5 text-body leading-relaxed text-texto-suave">
                            Podés ofrecerte como voluntario para este ciclo.
                            El sistema asignará el lugar disponible según
                            el orden de las postulaciones.
                        </p>

                        <button
                            type="button"
                            onClick={() => setConfirmando(true)}
                            disabled={enviando}
                            className="flex w-fit items-center gap-2 rounded-xl bg-tinta px-5 py-3 font-semibold text-white hover:bg-tinta-hover disabled:opacity-50"
                        >
                            <HandHeart size={19} />
                            Quiero postularme
                        </button>
                    </>
                )}
            </div>

            {confirmando && ciclo && (
                <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/40 p-4">
                    <div
                        role="dialog"
                        aria-modal="true"
                        aria-labelledby="titulo-confirmacion-voluntario"
                        className="w-full max-w-md rounded-2xl bg-white p-6 shadow-elevado"
                    >
                        <h2
                            id="titulo-confirmacion-voluntario"
                            className="mb-3 text-h3 font-bold text-tinta"
                        >
                            ¿Confirmás tu postulación?
                        </h2>

                        <p className="mb-5 leading-relaxed text-tinta">
                            Vas a postularte como voluntario para el ciclo
                            lectivo <strong>{ciclo.anio}</strong>.
                            El sistema te asignará el lugar disponible.
                        </p>

                        <div className="flex flex-wrap gap-3">
                            <button
                                type="button"
                                onClick={() => void confirmarPostulacion()}
                                disabled={enviando}
                                className="rounded-xl bg-tinta px-5 py-3 font-semibold text-white disabled:opacity-50"
                            >
                                {enviando ? 'Registrando...' : 'Sí, postularme'}
                            </button>

                            <button
                                type="button"
                                onClick={() => setConfirmando(false)}
                                disabled={enviando}
                                className="flex items-center gap-2 rounded-xl border border-borde-control px-5 py-3 font-semibold text-tinta"
                            >
                                <X size={18} />
                                Cancelar
                            </button>
                        </div>
                    </div>
                </div>
            )}
        </section>
    )
}
