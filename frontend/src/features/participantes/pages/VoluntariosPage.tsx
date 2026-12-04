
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
    cancelarPostulacion,
    type PostulacionVoluntario,
} from '../../../services/voluntarios'
import { ErrorApi } from '../../../services/errores'
import type { CicloLectivo } from '../../../types/api'
import { AvisoExito, EncabezadoPagina } from '../../../components/ui'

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
    const [confirmandoBaja, setConfirmandoBaja] = useState(false)
    const [mensajeBaja, setMensajeBaja] = useState('')

    async function bajarme() {
        if (!ciclo || !postulacion) return
        setEnviando(true)
        setErrorPostulacion('')
        try {
            await cancelarPostulacion(ciclo.anio)
            setMensajeBaja(
                postulacion.rol === 'TITULAR'
                    ? 'Listo, te bajaste como voluntario. Si había suplente, ahora es el titular.'
                    : 'Listo, te bajaste como voluntario suplente.'
            )
            setPostulacion(null)
            setConfirmandoBaja(false)
        } catch (err) {
            setErrorPostulacion(err instanceof Error ? err.message : 'No se pudo cancelar la postulación.')
            setConfirmandoBaja(false)
        } finally {
            setEnviando(false)
        }
    }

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
            const conflicto = err instanceof ErrorApi && err.status === 409

            if (conflicto && mensaje.includes('Cupo completo')) {
                setErrorPostulacion(
                    `Ya hay dos familias voluntarias para ${ciclo.anio}: titular y suplente. ¡Gracias por las ganas de colaborar!`
                )
            } else if (conflicto && mensaje.includes('rueda')) {
                setPostulacionesCerradas(true)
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
                descripcion="El primer cumple del año no tiene un cumple anterior, así que su colecta la junta una familia voluntaria. Se necesitan dos: titular y suplente."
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
                        La primera familia que se postula. Recauda la primera
                        colecta del año: recibe las transferencias, marca los
                        pagos y compra el regalo.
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
                        La segunda familia que se postula. Si el titular no
                        puede, recauda la primera colecta en su lugar.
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
                        className="rounded-xl border border-pagado/30 bg-pagado-bg p-5"
                    >
                        <div className="mb-2 flex items-center gap-2 text-pagado">
                            <CheckCircle2 size={24} />
                            <h3 className="font-bold">
                                ¡Ya estás registrado como voluntario!
                            </h3>
                        </div>

                        <p className="text-tinta">
                            Quedaste como voluntario{' '}
                            <strong>{postulacion.rol === 'TITULAR' ? 'titular' : 'suplente'}</strong>{' '}
                            para el ciclo lectivo {postulacion.cicloLectivo}.{' '}
                            {postulacion.rol === 'TITULAR'
                                ? 'Vas a recaudar la primera colecta del año.'
                                : 'Si el titular no puede, vas a recaudar la primera colecta en su lugar.'}
                        </p>
                    </div>
                )}

                {!cargando && !error && postulacion && !confirmandoBaja && (
                    <button
                        type="button"
                        onClick={() => setConfirmandoBaja(true)}
                        className="mt-4 min-h-11 font-semibold text-tinta underline underline-offset-4"
                    >
                        Ya no puedo ser voluntario
                    </button>
                )}

                {postulacion && confirmandoBaja && (
                    <div className="mt-4 flex flex-col gap-3 rounded-xl border-2 border-tinta p-5">
                        <p className="font-bold text-tinta">¿Te bajás como voluntario?</p>
                        <p className="text-tinta">
                            {postulacion.rol === 'TITULAR'
                                ? postulacionesCerradas
                                    ? 'El primer cumple del año lo va a recaudar el suplente en tu lugar.'
                                    : 'El suplente pasa a ser titular y queda lugar para otro suplente.'
                                : 'Si el titular no puede, la organización elige otra familia.'}
                        </p>
                        <div className="flex flex-wrap gap-3">
                            <button
                                type="button"
                                onClick={() => void bajarme()}
                                disabled={enviando}
                                className="rounded-xl bg-tinta px-5 py-3 font-semibold text-white disabled:opacity-50"
                            >
                                {enviando ? 'Cancelando...' : 'Sí, bajarme'}
                            </button>
                            <button
                                type="button"
                                onClick={() => setConfirmandoBaja(false)}
                                disabled={enviando}
                                className="rounded-xl border border-borde-control px-5 py-3 font-semibold text-tinta"
                            >
                                No, sigo
                            </button>
                        </div>
                    </div>
                )}

                {mensajeBaja && <AvisoExito className="mb-4">{mensajeBaja}</AvisoExito>}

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
                        La rueda de {ciclo.anio} ya está armada, así que este año
                        no se suman voluntarios. ¡Gracias por las ganas! Podés
                        postularte de nuevo el año que viene.
                    </p>
                )}

                {!cargando && ciclo && !error && !errorPostulacion && !postulacionesCerradas && !postulacion && (
                    <>
                        <p className="mb-5 text-body leading-relaxed text-texto-suave">
                            Podés ofrecerte como voluntario para este ciclo.
                            La primera familia que se postula queda como
                            titular y la segunda, como suplente.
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
                            lectivo <strong>{ciclo.anio}</strong>. Si sos la
                            primera familia quedás como titular; si sos la
                            segunda, como suplente.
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
