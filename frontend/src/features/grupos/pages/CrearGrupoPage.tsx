import { useEffect, useState } from 'react'
import type { FormEvent } from 'react'
import { Link, useLocation } from 'react-router'
import {
  ArrowLeft,
  Users,
  CalendarDays,
  CalendarClock,
  Cake,
  Vote,
  Fuel,
  DollarSign,
  Gift,
  Plus,
  Clock,
  Copy,
  CheckCircle,
} from 'lucide-react'

import { LogoRueda } from '../../../components/marca/LogoRueda'
import { MenuPerfil } from '../../auth/components/MenuPerfil'
import { obtenerMiCuenta } from '../../../services/cuenta'
import { crearGrupo } from '../../../services/grupos'

import type {
  IndiceGrupo,
  CreacionGrupoResponse,
} from '../../../services/grupos'

import type { Participante } from '../../../types/api'

const indices = [
  {
    id: 'nafta_ypf',
    nombre: 'Nafta súper YPF',
    unidad: 'Litros',
    Icono: Fuel,
  },
  {
    id: 'dolar_mep',
    nombre: 'Dólar MEP',
    unidad: 'Dólares',
    Icono: DollarSign,
  },
  {
    id: 'cajita_feliz',
    nombre: 'Cajita Feliz',
    unidad: 'Cajitas',
    Icono: Gift,
  },
] as const

const estiloInput =
  'w-full min-w-0 rounded-control border border-borde-control bg-superficie p-3 font-normal text-tinta'

function formatearFecha(fecha: string): string {
  return fecha.split('-').reverse().join('/')
}

function calcularFechaFin(fechaInicio: string): string {
  if (!fechaInicio) return ''

  const [anio, mes, dia] = fechaInicio.split('-').map(Number)

  const ultimoDia = new Date(anio + 1, mes, 0).getDate()

  const fecha = new Date(
    anio + 1,
    mes - 1,
    Math.min(dia, ultimoDia),
  )

  fecha.setDate(fecha.getDate() - 1)

  return [
    fecha.getFullYear(),
    String(fecha.getMonth() + 1).padStart(2, '0'),
    String(fecha.getDate()).padStart(2, '0'),
  ].join('-')
}

interface BorradorCreacion {
  cuentaId: string
  nombre: string
  fechaInicio: string
  hijosIds: string[]
  cantidades: Record<IndiceGrupo, string>
}

export function CrearGrupoPage() {
  const location = useLocation()
  const [borrador] = useState<BorradorCreacion | undefined>(
    () => location.state?.borrador,
  )

  const [cuenta, setCuenta] =
    useState<Participante | null>(null)

  const [cargando, setCargando] = useState(true)
  const [guardando, setGuardando] = useState(false)

  const [nombre, setNombre] = useState('')
  const [fechaInicio, setFechaInicio] = useState('')
  const [hijosIds, setHijosIds] = useState<string[]>([])

  const [cantidades, setCantidades] =
    useState<Record<IndiceGrupo, string>>({
      nafta_ypf: '',
      dolar_mep: '',
      cajita_feliz: '',
    })

  const [error, setError] = useState('')
  const [intento, setIntento] = useState(0)

  const [resultado, setResultado] =
    useState<CreacionGrupoResponse | null>(null)

  const [copiado, setCopiado] = useState(false)

  const fechaFin = calcularFechaFin(fechaInicio)

  useEffect(() => {

    let vigente = true

    async function cargarCuenta() {

      setCargando(true)
      setError('')

      try {

        const datos = await obtenerMiCuenta()

        if (vigente) {
          setCuenta(datos)
          if (borrador && borrador.cuentaId === datos.id) {
            setNombre(borrador.nombre)
            setFechaInicio(borrador.fechaInicio)
            setHijosIds(borrador.hijosIds.filter((id) =>
              datos.hijos?.some((hijo) => hijo.id === id),
            ))
            setCantidades(borrador.cantidades)
          }
        }

      } catch (err) {

        if (vigente) {
          setError(
            err instanceof Error
              ? err.message
              : 'No pudimos cargar tu cuenta.',
          )
        }

      } finally {

        if (vigente) {
          setCargando(false)
        }

      }
    }

    void cargarCuenta()

    return () => {
      vigente = false
    }

  }, [intento, borrador])

  function seleccionarHijo(id: string) {

    setHijosIds((anteriores) =>
      anteriores.includes(id)
        ? anteriores.filter((hijoId) => hijoId !== id)
        : [...anteriores, id],
    )
  }

  function actualizarCantidad(
    indice: IndiceGrupo,
    cantidad: string,
  ) {

    setCantidades((anteriores) => ({
      ...anteriores,
      [indice]: cantidad,
    }))
  }

  async function guardarGrupo(
    evento: FormEvent<HTMLFormElement>,
  ) {

    evento.preventDefault()

    if (!cuenta || guardando || resultado) return

    setError('')

    if (!nombre.trim()) {
      setError('Ingresá el nombre del grupo.')
      return
    }

    if (!fechaInicio) {
      setError('Seleccioná la fecha de inicio del ciclo lectivo.')
      return
    }

    if (hijosIds.length === 0) {
      setError('Seleccioná al menos un hijo para participar.')
      return
    }

    const opciones = indices.map((indice) => ({
      indice: indice.id,
      cantidadUnidades: Number(cantidades[indice.id]),
    }))

    if (
      opciones.some(
        (opcion) =>
          !Number.isInteger(opcion.cantidadUnidades) ||
          opcion.cantidadUnidades <= 0,
      )
    ) {
      setError('Las tres cantidades deben ser numeros enteros mayores que cero.')
      return
    }

    setGuardando(true)

    try {

      const respuesta = await crearGrupo({
        nombre: nombre.trim(),
        fechaInicio,
        hijosIds,
        opciones,
      })

      setResultado(respuesta)

      window.scrollTo({
        top: 0,
        behavior: 'smooth',
      })

    } catch (err) {

      setError(
        err instanceof Error
          ? err.message
          : 'No pudimos crear el grupo.',
      )

    } finally {

      setGuardando(false)

    }
  }

  async function copiarInvitacion() {

    if (!resultado) return

    try {

      await navigator.clipboard.writeText(
        resultado.invitacion.codigo,
      )

      setCopiado(true)
      setError('')

    } catch {

      setError(
        'No pudimos copiar el código automáticamente. Podés seleccionarlo y copiarlo manualmente.',
      )

    }
  }

  const hijos = cuenta?.hijos ?? []

  return (

    <main className="min-h-dvh bg-crema px-5 py-8">

      <div className="mx-auto flex w-full max-w-2xl flex-col gap-6">

        {/* Encabezado */}

        <header className="flex items-center justify-between gap-4">

          <LogoRueda />

          {cuenta && (
            <MenuPerfil
              nombre={cuenta.nombre}
              apellido={cuenta.apellido}
            />
          )}

        </header>

        <Link
          to="/mis-grupos"
          className="flex w-fit items-center gap-2 font-bold text-tinta hover:underline"
        >
          <ArrowLeft size={20} />
          Volver a mis grupos
        </Link>

        {/* Presentación */}

        <section className="relative isolate overflow-hidden rounded-panel bg-confeti-mostaza/55 p-6">

          <div
            aria-hidden="true"
            className="pointer-events-none absolute inset-0 -z-10"
          >

            <span className="absolute -right-10 -top-12 h-32 w-32 rounded-full bg-confeti-coral" />

            <span className="absolute -bottom-10 -right-8 h-28 w-28 rounded-full bg-confeti-turquesa" />

            <span className="absolute right-24 top-12 h-7 w-7 rounded-full bg-confeti-lila" />

          </div>

          <div className="flex flex-col gap-2 pr-20 sm:pr-32">

            <p className="text-caption font-bold uppercase tracking-widest text-tinta">
              Compartamos más alegrías
            </p>

            <h1 className="text-h1 font-extrabold text-tinta">

              {resultado
                ? '¡Grupo creado!'
                : 'Crear un grupo'}

            </h1>

            <p className="text-body text-tinta">

              {resultado
                ? 'Ya podés invitar a las demás familias.'
                : 'Organizá los cumpleaños de tu sala o curso.'}

            </p>

          </div>

        </section>

        {/* Cargando */}

        {cargando && (
          <p role="status" className="py-6 text-center text-texto-suave">
            Cargando información...
          </p>
        )}

        {/* Errores */}

        {error && (

          <div className="flex flex-col gap-3 rounded-control bg-error-bg p-4">

            <p role="alert" className="text-error">
              {error}
            </p>

            {!cuenta && !cargando && (

              <button
                type="button"
                onClick={() => setIntento((valor) => valor + 1)}
                className="font-bold text-error underline"
              >
                Volver a intentar
              </button>

            )}

          </div>

        )}

        {/* Grupo creado correctamente */}

        {resultado && (

          <>

            <section className="flex flex-col gap-4 rounded-card bg-confeti-turquesa/25 p-6">

              <div className="flex items-center gap-3">

                <CheckCircle size={30} />

                <h2 className="text-h2 font-extrabold text-tinta">
                  {resultado.grupo.nombre}
                </h2>

              </div>

              <p>
                Tu grupo fue creado correctamente.
              </p>

              <div className="rounded-control bg-superficie p-4">

                <p className="text-caption font-bold text-texto-suave">
                  Ciclo lectivo
                </p>

                <p className="mt-1 font-bold text-tinta">

                  {formatearFecha(resultado.ciclo.fechaInicio)}

                  {' al '}

                  {formatearFecha(resultado.ciclo.fechaFin)}

                </p>

              </div>

            </section>

            {/* Invitación */}

            <section className="flex flex-col gap-4 rounded-card bg-confeti-lila/25 p-6">

              <div className="flex items-center gap-3">

                <span className="flex h-12 w-12 items-center justify-center rounded-control bg-confeti-lila">

                  <Gift size={26} />

                </span>

                <h2 className="text-h2 font-extrabold text-tinta">
                  Invitá a otras familias
                </h2>

              </div>

              <p>
                Compartí este código con las familias
                que quieras incorporar al grupo.
              </p>

              <div className="select-all break-all rounded-control border border-borde bg-superficie p-4 text-center text-lead font-extrabold tracking-wide">

                {resultado.invitacion.codigo}

              </div>

              <button
                type="button"
                onClick={copiarInvitacion}
                className="flex min-h-12 items-center justify-center gap-2 rounded-full bg-confeti-lila px-5 font-extrabold text-tinta"
              >

                {copiado
                  ? <CheckCircle size={20} />
                  : <Copy size={20} />}

                {copiado
                  ? '¡Código copiado!'
                  : 'Copiar código de invitación'}

              </button>

              <p className="text-caption text-texto-suave">

                Válido hasta el{' '}

                {new Date(
                  resultado.invitacion.fechaExpiracion,
                ).toLocaleDateString('es-AR')}

              </p>

              <p className="rounded-control bg-superficie/70 p-3 text-caption font-semibold">

                Guardá el código antes de salir de esta pantalla.

              </p>

            </section>

            {/* Votación */}

            <section className="flex flex-col gap-3 rounded-card bg-confeti-mostaza/25 p-6">

              <div className="flex items-center gap-3">

                <Vote size={28} />

                <h2 className="text-h3 font-extrabold">
                  La votación ya está abierta
                </h2>

              </div>

              <p>
                Las familias tendrán 10 días para elegir
                el índice de referencia de las colectas.
                Vos también debés emitir tu voto.
              </p>

              <p className="font-bold">

                Cierre de votación:{' '}

                {new Date(
                  resultado.votacion.fechaVencimiento,
                ).toLocaleString('es-AR', {
                  dateStyle: 'short',
                  timeStyle: 'short',
                })}

              </p>

            </section>

            <Link
              to={`/grupos/${resultado.grupo.id}`}
              className="flex min-h-14 items-center justify-center gap-2 rounded-full bg-confeti-turquesa px-5 font-extrabold text-tinta"
            >
              <Vote size={22} />
              Realizar mi voto
            </Link>

          </>

        )}

        {/* Formulario de creación */}

        {!cargando && cuenta && !resultado && (

          <form
            onSubmit={guardarGrupo}
            className="flex flex-col gap-5"
          >

            {/* Datos del grupo */}

            <section className="flex flex-col gap-4 rounded-card bg-confeti-mostaza/25 p-5 sm:p-6">

              <div className="flex items-center gap-3">

                <span className="flex h-12 w-12 items-center justify-center rounded-control bg-confeti-mostaza">

                  <Users size={26} />

                </span>

                <h2 className="text-h3 font-extrabold">
                  Datos del grupo
                </h2>

              </div>

              <label className="flex flex-col gap-2 font-bold">

                Nombre del grupo

                <input
                  type="text"
                  required
                  maxLength={100}
                  value={nombre}
                  onChange={(e) => setNombre(e.target.value)}
                  placeholder="Ej.: Colorín Colorado - Sala 5"
                  className={estiloInput}
                />

              </label>

              <p className="text-caption text-texto-suave">
                Elegí un nombre que las familias puedan reconocer fácilmente.
              </p>

            </section>

            {/* Ciclo lectivo */}

            <section className="flex flex-col gap-4 rounded-card bg-confeti-lila/25 p-5 sm:p-6">

              <div className="flex items-center gap-3">

                <span className="flex h-12 w-12 items-center justify-center rounded-control bg-confeti-lila">

                  <CalendarDays size={26} />

                </span>

                <h2 className="text-h3 font-extrabold">
                  Ciclo lectivo
                </h2>

              </div>

              <div className="grid gap-4 sm:grid-cols-2">

                <label className="flex flex-col gap-2 font-bold">

                  Fecha de inicio

                  <input
                    type="date"
                    required
                    value={fechaInicio}
                    onChange={(e) =>
                      setFechaInicio(e.target.value)
                    }
                    className={estiloInput}
                  />

                </label>

                <div className="flex flex-col gap-2">

                  <span className="font-bold">
                    Fecha de finalización
                  </span>

                  <div className="rounded-control bg-superficie/70 p-3 font-bold">

                    {fechaFin
                      ? formatearFecha(fechaFin)
                      : 'Automática'}

                  </div>

                </div>

              </div>

              <p className="text-caption text-texto-suave">
                El ciclo dura un año desde la fecha de inicio.
                La finalización se calcula automáticamente.
              </p>

            </section>

            {/* Hijos participantes */}

            <section className="flex flex-col gap-4 rounded-card bg-confeti-turquesa/25 p-5 sm:p-6">

              <div className="flex items-center gap-3">

                <span className="flex h-12 w-12 items-center justify-center rounded-control bg-confeti-turquesa">

                  <Cake size={26} />

                </span>

                <h2 className="text-h3 font-extrabold">
                  ¿Quiénes participan?
                </h2>

              </div>

              <p>
                Seleccioná los hijos que forman parte de este grupo.
              </p>

              {hijos.length === 0 && (

                <div className="rounded-control bg-superficie p-4">

                  Todavía no tenés hijos registrados.
                  Agregá al menos uno para crear el grupo.

                </div>

              )}

              {hijos.map((hijo, indice) => (

                <label
                  key={hijo.id ?? indice}
                  className={`flex cursor-pointer items-center gap-4 rounded-control border-2 bg-superficie p-4 ${
                    hijo.id && hijosIds.includes(hijo.id)
                      ? 'border-confeti-turquesa'
                      : 'border-transparent'
                  }`}
                >

                  <input
                    type="checkbox"
                    disabled={!hijo.id}
                    checked={
                      !!hijo.id &&
                      hijosIds.includes(hijo.id)
                    }
                    onChange={() => {
                      if (hijo.id) {
                        seleccionarHijo(hijo.id)
                      }
                    }}
                    className="h-5 w-5 shrink-0 accent-confeti-turquesa"
                  />

                  <div className="flex flex-col gap-1">

                    <span className="font-extrabold">
                      {hijo.nombre}
                    </span>

                    <span className="text-caption text-texto-suave">

                      {formatearFecha(hijo.fechaNacimiento)}

                    </span>

                    {!hijo.id && (
                      <span className="text-caption text-error">
                        Este hijo no tiene identificador válido.
                      </span>
                    )}

                  </div>

                </label>

              ))}

              <Link
                to="/mi-cuenta/hijos"
                state={{
                  origen: '/crear-grupo',
                  borrador: {
                    cuentaId: cuenta.id,
                    nombre,
                    fechaInicio,
                    hijosIds,
                    cantidades,
                  },
                }}
                className="flex w-fit items-center gap-2 font-bold text-tinta underline underline-offset-4"
              >

                <Plus size={20} />

                Registrar otro hijo

              </Link>

            </section>

            {/* Configuración de votación */}

            <section className="flex flex-col gap-4 rounded-card bg-confeti-coral/15 p-5 sm:p-6">

              <div className="flex items-center gap-3">

                <span className="flex h-12 w-12 items-center justify-center rounded-control bg-confeti-coral/50">

                  <Vote size={26} />

                </span>

                <h2 className="text-h3 font-extrabold">
                  Configuración de la votación
                </h2>

              </div>

              <p>
                Definí las cantidades de referencia que podrán
                elegir las familias para calcular sus aportes.
              </p>

              <p className="rounded-control bg-superficie/70 p-4 text-caption font-semibold">
                Una vez creado el grupo, las cantidades quedarán
                establecidas. Las familias podrán elegir una opción
                y modificar su voto hasta el cierre, pero no cambiar
                las cantidades configuradas.
              </p>

              {indices.map(({ id, nombre, unidad, Icono }) => (

                <label
                  key={id}
                  className="flex items-center gap-3 rounded-control bg-superficie p-4"
                >

                  <span className="flex h-10 w-10 shrink-0 items-center justify-center rounded-control bg-confeti-coral/15">

                    <Icono size={22} />

                  </span>

                  <div className="min-w-0 flex-1">

                    <p className="font-extrabold">
                      {nombre}
                    </p>

                    <p className="text-caption text-texto-suave">
                      {unidad}
                    </p>

                  </div>

                  <input
                    type="number"
                    required
                    min="1"
                    step="1"
                    inputMode="decimal"
                    value={cantidades[id]}
                    onChange={(e) =>
                      actualizarCantidad(id, e.target.value)
                    }
                    placeholder="0"
                    aria-label={`Cantidad de ${nombre}`}
                    className="w-24 rounded-control border border-borde-control bg-superficie p-3 text-center font-bold"
                  />

                </label>

              ))}

              <div className="flex items-start gap-3 rounded-control bg-superficie/70 p-4">

                <Clock size={22} className="shrink-0" />

                <p className="text-caption">
                  La votación permanecerá abierta durante
                  10 días desde la creación del grupo.
                </p>

              </div>

            </section>

            {/* Inflación y actualización de aportes */}

            <section className="flex flex-col gap-4 rounded-card bg-confeti-mostaza/25 p-5 sm:p-6">
              <div className="flex items-center gap-3">
                <span className="flex h-12 w-12 shrink-0 items-center justify-center rounded-control bg-confeti-mostaza">
                  <CalendarClock size={26} />
                </span>
                <h2 className="text-h3 font-extrabold">
                  ¿Cómo se actualizan los aportes?
                </h2>
              </div>
              <p>
                Para acompañar la inflación y mantener el valor de los
                regalos durante todo el ciclo lectivo, se utilizará
                el índice elegido por el grupo como referencia.
              </p>
              <p className="rounded-control bg-superficie/80 p-4 font-bold">
                El importe en pesos de cada aporte se calculará e informará
                el día anterior al cumpleaños, según el valor vigente
                del índice elegido.
              </p>
              <p>Una vez informado, el importe quedará fijo para esa colecta.</p>
              <p className="text-caption text-texto-suave">
                Se vota una referencia de valor, no un monto fijo en pesos.
              </p>
            </section>

            {/* Confirmación */}

            <button
              type="submit"
              disabled={guardando || hijosIds.length === 0}
              className="flex min-h-14 w-full items-center justify-center gap-2 rounded-full bg-confeti-turquesa px-5 font-extrabold text-tinta transition-colors hover:bg-confeti-turquesa/80 disabled:cursor-not-allowed disabled:opacity-50"
            >

              <Plus size={22} />

              {guardando
                ? 'Creando grupo...'
                : 'Crear grupo'}

            </button>

          </form>

        )}

        {/* Pie de pantalla */}

        <footer className="flex flex-col items-center gap-3 border-t border-borde pt-6">

          <div
            className="flex items-center gap-2"
            aria-hidden="true"
          >

            <span className="h-3 w-3 rounded-full bg-confeti-mostaza" />
            <span className="h-3 w-3 rounded-full bg-confeti-turquesa" />
            <span className="h-3 w-3 rounded-full bg-confeti-coral" />
            <span className="h-3 w-3 rounded-full bg-confeti-lila" />

          </div>

          <p className="text-center text-caption font-semibold text-texto-suave">
            Pequeños aportes, grandes alegrías.
          </p>

        </footer>

      </div>

    </main>

  )
}
