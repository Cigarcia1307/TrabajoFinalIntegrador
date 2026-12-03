
import { useEffect, useState } from 'react'
import type { FormEvent } from 'react'
import { Link } from 'react-router'
import { ArrowLeft, Cake, Plus } from 'lucide-react'
import { obtenerUsuarioActual } from '../../../services/auth'
import {
    marcarAvisoFechaVisto,
    obtenerParticipante,
    agregarBeneficiario,
    solicitarCambioFechaBeneficiario,
} from '../../../services/participantes'
import type { Participante } from '../../../types/api'
import { AvisoResultadoFecha } from '../components/AvisoResultadoFecha'
import { AvisoExito, EncabezadoPagina } from '../../../components/ui'
import {
    fechaMaximaNacimiento,
    fechaMinimaNacimiento,
    validarFechaNacimiento,
} from '../../../lib/fechaNacimiento'

export function MisHijosPage() {
    const [participante, setParticipante] = useState<Participante | null>(null)
    const [cargando, setCargando] = useState(true)
    const [guardando, setGuardando] = useState(false)
    const [error, setError] = useState('')
    const [mensaje, setMensaje] = useState('')
    const [nombre, setNombre] = useState('')
    const [fechaNacimiento, setFechaNacimiento] = useState('')
    const [indiceEditando, setIndiceEditando] = useState<number | null>(null)
    const [fechaIncompleta, setFechaIncompleta] = useState(false)
    const [mostrarErrorFecha, setMostrarErrorFecha] = useState(false)
    const errorFecha = validarFechaNacimiento(fechaNacimiento, fechaIncompleta)

    async function entendido(indice: number) {
        if (!participante) return
        setGuardando(true)
        try {
            setParticipante(await marcarAvisoFechaVisto(participante.id, indice))
        } catch (err) {
            setError(err instanceof Error ? err.message : 'No se pudo actualizar el aviso.')
        } finally {
            setGuardando(false)
        }
    }

    useEffect(() => {
        let activo = true

        async function cargarHijos() {
            try {
                const usuario = await obtenerUsuarioActual()
                const datos = await obtenerParticipante(usuario.id)

                if (activo) setParticipante(datos)
            } catch (err) {
                if (activo) {
                    setError(
                        err instanceof Error
                            ? err.message
                            : 'No se pudieron cargar los hijos.'
                    )
                }
            } finally {
                if (activo) setCargando(false)
            }
        }

        void cargarHijos()

        return () => {
            activo = false
        }
    }, [])
    function editarHijo(indice: number) {
        if (!participante) return

        const hijo = participante.hijos[indice]

        setIndiceEditando(indice)
        setNombre(hijo.nombre)
        setFechaNacimiento(hijo.fechaNacimientoSolicitada ?? hijo.fechaNacimiento)
        setFechaIncompleta(false)
        setMostrarErrorFecha(false)
        setError('')
        setMensaje('')
    }

    async function registrarHijo(e: FormEvent<HTMLFormElement>) {
        e.preventDefault()

        if (!participante || guardando) return

        if (errorFecha) {
            setMostrarErrorFecha(true)
            return
        }

        setError('')
        setMensaje('')
        setGuardando(true)

        try {
            let actualizado: Participante

            if (indiceEditando !== null) {
                const hijo = participante.hijos[indiceEditando]
                actualizado = await solicitarCambioFechaBeneficiario(
                    participante.id,
                    indiceEditando,
                    fechaNacimiento
                )
                setMensaje(
                    fechaNacimiento === hijo.fechaNacimiento &&
                        hijo.fechaNacimientoSolicitada
                        ? 'La solicitud de cambio fue cancelada.'
                        : fechaNacimiento === hijo.fechaNacimiento
                            ? 'La fecha no tuvo cambios.'
                            : 'Solicitud enviada. Un administrador debe aprobar la nueva fecha.'
                )
            } else {
                actualizado = await agregarBeneficiario(participante.id, {
                    nombre: nombre.trim(),
                    fechaNacimiento,
                })
                setMensaje('¡Hijo registrado correctamente!')
            }

            setParticipante(actualizado)
            setNombre('')
            setFechaNacimiento('')
            setFechaIncompleta(false)
            setMostrarErrorFecha(false)
            setIndiceEditando(null)
        } catch (err) {
            setError(
                err instanceof Error
                    ? err.message
                    : 'No se pudo registrar el hijo.'
            )
        } finally {
            setGuardando(false)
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
                color="mostaza"
                etiqueta="Pequeñas grandes alegrías"
                titulo="Mis hijos"
                descripcion="Consultá los cumpleaños de tus hijos registrados en nuestra rueda."
            />

            {cargando && <p>Cargando información...</p>}

            {error && (
                <p role="alert" className="rounded-xl bg-error-bg p-3 text-error">
                    {error}
                </p>
            )}

            {mensaje && <AvisoExito>{mensaje}</AvisoExito>}

            {!cargando && participante && (
                <>
                    <div className="grid gap-4 sm:grid-cols-2">
                        {participante.hijos?.length ? (
                            participante.hijos.map((hijo, indice) => (
                                <article
                                    key={`${hijo.nombre}-${indice}`}
                                    className="rounded-2xl border border-borde bg-white p-6 shadow-sutil"
                                >
                                    <Cake className="mb-3 text-tinta" size={25} />

                                    <h2 className="text-h3 font-bold text-tinta">
                                        {hijo.nombre}
                                    </h2>

                                    <p className="mt-2 text-texto-suave">
                                        Fecha de nacimiento:{' '}
                                        {hijo.fechaNacimiento
                                            ? hijo.fechaNacimiento.split('-').reverse().join('/')
                                            : 'Sin registrar'}
                                    </p>
                                    <div className="mt-3">
                                        <AvisoResultadoFecha
                                            hijo={hijo}
                                            guardando={guardando}
                                            onEntendido={() => void entendido(indice)}
                                        />
                                    </div>
                                    {hijo.fechaNacimientoSolicitada && (
                                        <p className="mt-2 rounded-xl bg-pendiente-bg p-3 text-body text-pendiente">
                                            Cambio solicitado:{' '}
                                            {hijo.fechaNacimientoSolicitada.split('-').reverse().join('/')}
                                            {' · Pendiente de aprobación'}
                                        </p>
                                    )}
                                    <button
                                        type="button"
                                        onClick={() => editarHijo(indice)}
                                        className="mt-4 rounded-xl border border-tinta px-4 py-2 font-semibold text-tinta hover:bg-confeti-turquesa/15"
                                    >
                                        Editar
                                    </button>
                                </article>
                            ))
                        ) : (
                            <p className="text-texto-suave">
                                Todavía no tenés hijos registrados.
                            </p>
                        )}
                    </div>

                    <div className="rounded-2xl border border-borde bg-white p-6 shadow-sutil">
                        <div className="mb-5 flex items-center gap-3">
              <span className="flex h-11 w-11 items-center justify-center rounded-xl bg-confeti-turquesa/25 text-tinta">
                <Plus size={23} />
              </span>

                            <h2 className="text-h3 font-bold text-tinta">
                                {indiceEditando !== null ? 'Solicitar cambio de cumpleaños' : 'Agregar un hijo'}
                            </h2>
                        </div>

                        <form onSubmit={registrarHijo} className="flex flex-col gap-4">
                            {indiceEditando === null ? (
                                <label className="flex flex-col gap-2 font-medium text-tinta">
                                    Nombre del hijo
                                    <input
                                        type="text"
                                        required
                                        maxLength={100}
                                        value={nombre}
                                        onChange={(e) => setNombre(e.target.value)}
                                        placeholder="Ej.: Martina"
                                        className="rounded-xl border border-borde-control p-3 outline-none focus:border-tinta"
                                    />
                                </label>
                                ) : (
                                    <p className="font-semibold text-tinta">
                                        {participante.hijos[indiceEditando]?.nombre}
                                    </p>
                                )}

                            <label className="flex flex-col gap-2 font-medium text-tinta">
                                Fecha de nacimiento
                                <input
                                    type="date"
                                    required
                                    value={fechaNacimiento}
                                    min={fechaMinimaNacimiento()}
                                    max={fechaMaximaNacimiento()}
                                    onChange={(e) => {
                                        setFechaNacimiento(e.target.value)
                                        setFechaIncompleta(e.target.validity.badInput)
                                    }}
                                    onBlur={() => setMostrarErrorFecha(true)}
                                    aria-invalid={mostrarErrorFecha && errorFecha !== null}
                                    aria-describedby="error-fecha-hijo"
                                    className="rounded-xl border border-borde-control p-3 outline-none focus:border-tinta aria-[invalid=true]:border-error"
                                />
                                <span
                                    id="error-fecha-hijo"
                                    role="alert"
                                    className="text-body font-normal text-error"
                                >
                                    {mostrarErrorFecha ? errorFecha : null}
                                </span>
                            </label>

                            <button
                                type="submit"
                                disabled={
                                    guardando ||
                                    (indiceEditando === null && !nombre.trim())
                                }
                                className="flex w-fit items-center gap-2 rounded-xl bg-tinta px-5 py-3 font-semibold text-white transition-colors hover:bg-tinta-hover disabled:cursor-not-allowed disabled:opacity-50"
                            >
                                <Plus size={18} />
                                {guardando
                                    ? 'Guardando...'
                                    : indiceEditando !== null
                                        ? 'Enviar solicitud'
                                        : 'Registrar hijo'}
                            </button>
                        </form>
                    </div>
                </>
            )}
        </section>
    )
}
