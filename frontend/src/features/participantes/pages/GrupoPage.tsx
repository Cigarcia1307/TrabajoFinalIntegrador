import { useEffect, useMemo, useState } from 'react'
import { Baby, BellRing, ChevronDown, Mail, Pencil, Phone, Search } from 'lucide-react'
import { AvatarCumpleanero, AvisoExito, Boton, Card, EncabezadoPagina } from '../../../components/ui'
import { obtenerUsuarioActual } from '../../../services/auth'
import {
  listarParticipantes,
  actualizarParticipante,
  aprobarCambioFechaBeneficiario,
  rechazarCambioFechaBeneficiario,
  type ParticipanteRequest,
} from '../../../services/participantes'
import type { Participante, UsuarioActual } from '../../../types/api'
import { fechaLegible, pedidosPendientes } from '../lib/pedidosFecha'

const formularioInicial: ParticipanteRequest = {
  nombre: '',
  apellido: '',
  email: '',
  telefono: '',
  cbuAlias: '',
}

export function GrupoPage() {
  const [participantes, setParticipantes] = useState<Participante[]>([])
  const [usuario, setUsuario] = useState<UsuarioActual | null>(null)
  const [busqueda, setBusqueda] = useState('')
  const [cargando, setCargando] = useState(true)
  const [guardando, setGuardando] = useState(false)
  const [error, setError] = useState('')
  const [mensaje, setMensaje] = useState('')
  const [editando, setEditando] = useState<string | null>(null)
  const [formulario, setFormulario] =
      useState<ParticipanteRequest>(formularioInicial)

  async function cargarParticipantes() {
    setCargando(true)
    setError('')

    try {
      const datos = await listarParticipantes()
      setParticipantes(datos)
    } catch (err) {
      setError(
          err instanceof Error
              ? err.message
              : 'No se pudieron cargar los participantes.',
      )
    } finally {
      setCargando(false)
    }
  }

  useEffect(() => {
    let activo = true

    async function cargarInicial() {
      try {
        const [datos, usuarioActual] = await Promise.all([
          listarParticipantes(),
          obtenerUsuarioActual(),
        ])
        if (activo) {
          setParticipantes(datos)
          setUsuario(usuarioActual)
        }
      } catch (err) {
        if (activo) {
          setError(
              err instanceof Error
                  ? err.message
                  : 'No se pudieron cargar los participantes.',
          )
        }
      } finally {
        if (activo) setCargando(false)
      }
    }

    void cargarInicial()

    return () => {
      activo = false
    }
  }, [])

  function puedeEditar(participante: Participante): boolean {
    return usuario !== null &&
        (usuario.rol === 'ADMINISTRADOR' || usuario.id === participante.id)
  }

  const pedidos = useMemo(
      () => (usuario?.rol === 'ADMINISTRADOR' ? pedidosPendientes(participantes) : []),
      [participantes, usuario],
  )

  const participantesFiltrados = useMemo(() => {
    const termino = busqueda.trim().toLowerCase()

    if (!termino) return participantes

    return participantes.filter((p) => {
      const verContacto = usuario?.rol === 'ADMINISTRADOR'
      const texto = `${p.nombre} ${p.apellido}${verContacto ? ` ${p.email ?? ''} ${p.telefono ?? ''}` : ''}`
      return texto.toLowerCase().includes(termino)
    })
  }, [participantes, busqueda, usuario])

  function comenzarEdicion(p: Participante) {
    setEditando(p.id)
    setMensaje('')
    setError('')
    setFormulario({
      nombre: p.nombre,
      apellido: p.apellido,
      email: p.email ?? '',
      telefono: p.telefono ?? '',
      cbuAlias: p.cbuAlias ?? '',
    })
  }

  function cancelarEdicion() {
    setEditando(null)
    setFormulario(formularioInicial)
  }

  async function guardarEdicion(e: React.FormEvent<HTMLFormElement>) {
    e.preventDefault()

    if (!editando) return

    setGuardando(true)
    setError('')
    setMensaje('')

    try {
      await actualizarParticipante(editando, formulario)
      setMensaje('Participante actualizado correctamente.')
      setEditando(null)
      setFormulario(formularioInicial)
      await cargarParticipantes()
    } catch (err) {
      setError(
          err instanceof Error
              ? err.message
              : 'No se pudo actualizar el participante.',
      )
    } finally {
      setGuardando(false)
    }
  }

  async function resolverSolicitud(
      participanteId: string,
      indice: number,
      aprobar: boolean,
  ) {
    setGuardando(true)
    setError('')
    setMensaje('')
    try {
      if (aprobar) {
        await aprobarCambioFechaBeneficiario(participanteId, indice)
      } else {
        await rechazarCambioFechaBeneficiario(participanteId, indice)
      }
      setMensaje(aprobar ? 'Cambio de cumpleaños aprobado.' : 'Solicitud rechazada.')
      await cargarParticipantes()
    } catch (err) {
      setError(
          err instanceof Error
              ? err.message
              : 'No se pudo resolver la solicitud.',
      )
    } finally {
      setGuardando(false)
    }
  }

  return (
      <section className="flex flex-col gap-6">
        <EncabezadoPagina
            color="lila"
            etiqueta="Juntos es mejor"
            titulo="Mi grupo escolar"
            descripcion="Familias que integran nuestra comunidad de cumpleaños."
        >
          {!cargando && !error && (
              <div className="inline-flex items-center gap-3 rounded-full bg-superficie px-4 py-2">
                <span className="text-h2 font-extrabold tabular-nums">{participantes.length}</span>
                <span className="text-caption font-bold text-tinta">familias activas</span>
              </div>
          )}
        </EncabezadoPagina>

        {pedidos.length > 0 && (
            <section
                aria-labelledby="titulo-pedidos"
                className="flex flex-col gap-4 rounded-card border border-pendiente/30 bg-pendiente-bg p-5 shadow-sutil"
            >
              <h2 id="titulo-pedidos" className="flex items-center gap-2 text-h3 font-extrabold text-tinta">
                <BellRing size={22} aria-hidden />
                {pedidos.length === 1 ? 'Tenés 1 pedido para revisar' : `Tenés ${pedidos.length} pedidos para revisar`}
              </h2>
              <ul className="flex flex-col gap-3">
                {pedidos.map(({ participante, hijo, indice }) => (
                    <li
                        key={`${participante.id}-${indice}`}
                        className="flex flex-col gap-3 rounded-control bg-superficie p-4 sm:flex-row sm:items-center sm:justify-between"
                    >
                      <p className="text-body">
                  <span className="font-bold">
                    {participante.nombre} {participante.apellido}
                  </span>{' '}
                        pidió cambiar el cumple de <span className="font-bold">{hijo.nombre}</span>:{' '}
                        <span className="tabular-nums whitespace-nowrap">
                    {fechaLegible(hijo.fechaNacimiento)} → {fechaLegible(hijo.fechaNacimientoSolicitada ?? '')}
                  </span>
                      </p>
                      <div className="flex shrink-0 gap-2">
                        <Boton disabled={guardando} onClick={() => void resolverSolicitud(participante.id, indice, true)}>
                          Aprobar
                        </Boton>
                        <Boton
                            variante="secundario"
                            disabled={guardando}
                            onClick={() => void resolverSolicitud(participante.id, indice, false)}
                        >
                          Rechazar
                        </Boton>
                      </div>
                    </li>
                ))}
              </ul>
            </section>
        )}

        <label
            htmlFor="buscar-participante"
            className="relative block"
        >
          <span className="sr-only">Buscar participante</span>
          <Search
              size={20}
              aria-hidden
              className="pointer-events-none absolute left-4 top-1/2 -translate-y-1/2 text-texto-suave"
          />
          <input
              id="buscar-participante"
              type="search"
              value={busqueda}
              onChange={(e) => setBusqueda(e.target.value)}
              placeholder={usuario?.rol === 'ADMINISTRADOR' ? 'Buscar por nombre, email o teléfono...' : 'Buscar por nombre o apellido...'}
              className="w-full rounded-full border border-borde-control bg-superficie py-3 pl-12 pr-4 text-body"
          />
        </label>

        {mensaje && <AvisoExito>{mensaje}</AvisoExito>}

        {cargando && (
            <p className="text-texto-suave">Cargando participantes...</p>
        )}

        {error && (
            <Card>
              <p role="alert" className="text-error">{error}</p>
            </Card>
        )}

        {!cargando && !error && participantesFiltrados.length === 0 && (
            <Card>
              <p className="text-texto-suave">
                {participantes.length === 0
                    ? 'Todavía no hay participantes registrados.'
                    : 'No encontramos participantes con esa búsqueda.'}
              </p>
            </Card>
        )}

        {!cargando && !error && participantesFiltrados.length > 0 && (
            <div className="grid gap-4 xl:grid-cols-2">
              {participantesFiltrados.map((p, index) => (
                  <Card key={p.id} elevada className="flex flex-col gap-3">
                    {editando === p.id && puedeEditar(p) ? (
                        <form onSubmit={guardarEdicion} className="flex flex-col gap-3">
                          <h2 className="text-lead font-bold text-tinta">
                            Editar participante
                          </h2>

                          <label className="flex flex-col gap-1 text-body font-semibold">
                            Nombre
                            <input
                                required
                                value={formulario.nombre}
                                onChange={(e) =>
                                    setFormulario({ ...formulario, nombre: e.target.value })
                                }
                                className="rounded-control border border-borde-control bg-superficie p-3"
                            />
                          </label>

                          <label className="flex flex-col gap-1 text-body font-semibold">
                            Apellido
                            <input
                                required
                                value={formulario.apellido}
                                onChange={(e) =>
                                    setFormulario({ ...formulario, apellido: e.target.value })
                                }
                                className="rounded-control border border-borde-control bg-superficie p-3"
                            />
                          </label>

                          <label className="flex flex-col gap-1 text-body font-semibold">
                            Email
                            <input
                                type="email"
                                required
                                value={formulario.email}
                                onChange={(e) =>
                                    setFormulario({ ...formulario, email: e.target.value })
                                }
                                className="rounded-control border border-borde-control bg-superficie p-3"
                            />
                          </label>

                          <label className="flex flex-col gap-1 text-body font-semibold">
                            Teléfono
                            <input
                                value={formulario.telefono}
                                onChange={(e) =>
                                    setFormulario({ ...formulario, telefono: e.target.value })
                                }
                                className="rounded-control border border-borde-control bg-superficie p-3"
                            />
                          </label>

                          <label className="flex flex-col gap-1 text-body font-semibold">
                            CBU o alias
                            <input
                                value={formulario.cbuAlias}
                                onChange={(e) =>
                                    setFormulario({ ...formulario, cbuAlias: e.target.value })
                                }
                                className="rounded-control border border-borde-control bg-superficie p-3"
                            />
                          </label>

                          <Boton type="submit" anchoCompleto disabled={guardando}>
                            {guardando ? 'Guardando...' : 'Guardar cambios'}
                          </Boton>

                          <Boton
                              type="button"
                              variante="secundario"
                              anchoCompleto
                              onClick={cancelarEdicion}
                              disabled={guardando}
                          >
                            Cancelar
                          </Boton>
                        </form>
                    ) : (
                        <>
                          <div className="flex items-start justify-between gap-3">
                            <div className="flex items-center gap-3">
                              <AvatarCumpleanero
                                  ordenEnLaRueda={index + 1}
                                  nombre={p.nombre}
                                  tamano="lg"
                              />
                              <div>
                                <h2 className="text-lead font-extrabold">
                                  {p.nombre} {p.apellido}
                                </h2>
                                {usuario?.id === p.id && (
                                    <span className="ml-0 mt-1 inline-flex rounded-full bg-[#e6f7f4] px-3 py-1 text-caption font-bold text-tinta">Mi familia</span>
                                )}
                                <span
                                    className={`mt-1 inline-flex rounded-full px-3 py-1 text-caption font-bold ${
                                        p.activo
                                            ? 'bg-pagado-bg text-pagado'
                                            : 'bg-no-participa-bg text-no-participa'
                                    }`}
                                >
                          {p.activo ? 'Activo' : 'Inactivo'}
                        </span>
                              </div>
                            </div>
                            {puedeEditar(p) && (
                                <Boton
                                    variante="texto"
                                    onClick={() => comenzarEdicion(p)}
                                    className="min-h-11 shrink-0"
                                    aria-label={`Editar a ${p.nombre} ${p.apellido}`}
                                    title="Editar participante"
                                >
                                  <Pencil size={18} aria-hidden />
                                  <span className="hidden sm:inline">Editar</span>
                                </Boton>
                            )}
                          </div>

                          {puedeEditar(p) && (
                              <dl className="grid gap-2 border-t border-borde pt-3">
                                <div className="flex items-center gap-2 text-caption text-texto-suave">
                                  <Mail size={16} aria-hidden />
                                  <dt className="sr-only">Email</dt>
                                  <dd className="[overflow-wrap:anywhere]">{p.email}</dd>
                                </div>
                                {p.telefono && (
                                    <div className="flex items-center gap-2 text-caption text-texto-suave">
                                      <Phone size={16} aria-hidden />
                                      <dt className="sr-only">Teléfono</dt>
                                      <dd>{p.telefono}</dd>
                                    </div>
                                )}
                              </dl>
                          )}

                          {p.hijos?.length > 0 && (
                              <details className={`group rounded-control p-3 ${['bg-[#f3edff]', 'bg-[#e6f7f4]', 'bg-[#fff5e2]'][index % 3]}`}>
                                <summary className="flex cursor-pointer list-none items-center gap-2 text-caption font-bold text-tinta [&::-webkit-details-marker]:hidden">
                                  <Baby size={18} aria-hidden />
                                  <span className="flex-1">Beneficiarios ({p.hijos.length})</span>
                                  <ChevronDown size={18} className="transition-transform group-open:rotate-180" aria-hidden />
                                </summary>
                                <div className="mt-3 border-t border-borde pt-3">
                                  <p className="text-caption text-tinta">
                                    {p.hijos.map((hijo) => hijo.nombre).join(' · ')}
                                  </p>
                                  {usuario?.rol === 'ADMINISTRADOR' && p.hijos.some((hijo) => hijo.fechaNacimientoSolicitada) && (
                                      <span className="mt-2 inline-flex rounded-full bg-pendiente-bg px-3 py-1 text-caption font-bold text-pendiente">
                            Cambio de fecha pendiente: revisalo arriba
                          </span>
                                  )}
                                </div>
                              </details>
                          )}
                        </>
                    )}
                  </Card>
              ))}
            </div>
        )}
      </section>
  )
}
