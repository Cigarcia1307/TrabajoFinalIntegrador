import { useState } from 'react'
import { CheckCircle2, Hand, TriangleAlert } from 'lucide-react'
import { Boton, Card } from '../../../components/ui'
import { cantidadConUnidad, formatearARS, formatearFechaCorta } from '../../../lib/formato'
import type { CargaCotizacion, IndiceId } from '../../../types/api'
import type { DatosIndices } from '../hooks/useIndices'
import { estadoPrecio, necesitaCarga, type EstadoPrecio } from '../lib/estadoPrecio'

interface Props {
  datos: DatosIndices
  enviando: boolean
  onCargar: (indice: IndiceId, carga: CargaCotizacion) => Promise<boolean>
}

/**
 * Solo ADMINISTRADOR. Muestra el precio de hoy de cada índice y permite cargar
 * uno a mano: es la fuente de la Cajita Feliz y el respaldo de los automáticos.
 */
export function PreciosIndices({ datos, enviando, onCargar }: Props) {
  const estados = Object.fromEntries(
    datos.catalogo.map((i) => [i.id, estadoPrecio(i.id, datos.cotizaciones[i.id])]),
  ) as Record<IndiceId, EstadoPrecio>
  // El formulario arranca en el índice que necesita atención (o en la Cajita, que siempre es manual).
  const [indice, setIndice] = useState<IndiceId>(
    () => datos.catalogo.find((i) => necesitaCarga(estados[i.id]))?.id ?? 'cajita_feliz',
  )
  const [valor, setValor] = useState('')
  const numero = Number(valor)
  const valido = valor !== '' && Number.isFinite(numero) && numero > 0
  const elegido = datos.catalogo.find((i) => i.id === indice)

  return (
    <Card className="flex flex-col gap-5">
      <header>
        <h2 className="text-h3 font-extrabold">Precios de los índices</h2>
        <p className="text-caption text-texto-suave">
          Con estos valores se calcula el monto de cada cumple cuando se congela. El dólar y la nafta se actualizan
          solos; solo tenés que cargarlos si dicen "Sin actualizar". La Cajita Feliz se carga siempre a mano.
        </p>
      </header>

      <ul className="divide-y divide-borde">
        {datos.catalogo.map((i) => {
          const c = datos.cotizaciones[i.id]
          return (
            <li key={i.id} className="flex flex-wrap items-baseline justify-between gap-x-4 gap-y-1 py-3">
              <div className="flex flex-col gap-1">
                <p className="font-bold">{i.nombre}</p>
                <EtiquetaEstado estado={estados[i.id]} fecha={c?.fecha} />
              </div>
              <p className="text-caption tabular-nums">
                {c ? (
                  <>
                    <span className="font-bold">
                      {cantidadConUnidad(1, i.unidad, i.unidadPlural)} = {formatearARS(c.valorUnitarioArs)}
                    </span>{' '}
                    al {formatearFechaCorta(c.fecha)}
                    {c.fuente === 'cargada' && ' · cargado a mano'}
                  </>
                ) : (
                  <span className="font-bold text-error">Sin precio</span>
                )}
              </p>
            </li>
          )
        })}
      </ul>

      <form
        className="flex flex-col gap-3 rounded-control bg-crema p-4"
        onSubmit={async (e) => {
          e.preventDefault()
          if (valido && (await onCargar(indice, { valorUnitarioArs: numero }))) setValor('')
        }}
      >
        <div>
          <p className="font-bold">Cargar un precio de hoy</p>
          <p className="text-caption text-texto-suave">
            Hace falta si un índice dice "Sin actualizar" y para la Cajita Feliz.
          </p>
        </div>
        <div className="flex flex-col gap-3 sm:flex-row sm:items-end">
          <label className="flex flex-col gap-1 text-caption font-semibold">
            Índice
            <select
              value={indice}
              onChange={(e) => setIndice(e.target.value as IndiceId)}
              className="h-11 rounded-control border-2 border-borde-control bg-superficie px-3 text-body"
            >
              {datos.catalogo.map((i) => (
                <option key={i.id} value={i.id}>
                  {i.nombre}
                </option>
              ))}
            </select>
          </label>
          <label className="flex flex-col gap-1 text-caption font-semibold">
            Precio de 1 {elegido?.unidad ?? 'unidad'} (en pesos)
            <input
              type="number"
              inputMode="decimal"
              min={0.01}
              step={0.01}
              value={valor}
              onChange={(e) => setValor(e.target.value)}
              className="h-11 w-40 rounded-control border-2 border-borde-control bg-superficie px-3 text-body tabular-nums"
            />
          </label>
          <Boton type="submit" variante="secundario" disabled={!valido || enviando}>
            {enviando ? 'Guardando…' : 'Guardar precio'}
          </Boton>
        </div>
      </form>
    </Card>
  )
}

/** Estado del precio de un índice, con lo que tiene que hacer la organización. */
function EtiquetaEstado({ estado, fecha }: { estado: EstadoPrecio; fecha?: string }) {
  const desde = fecha ? formatearFechaCorta(fecha) : ''
  const estilos: Record<EstadoPrecio, { clase: string; Icono: typeof CheckCircle2; texto: string }> = {
    'al-dia': {
      clase: 'bg-pagado-bg text-pagado',
      Icono: CheckCircle2,
      texto: 'Al día · se actualiza solo',
    },
    'respaldo-manual': {
      clase: 'bg-pendiente-bg text-pendiente',
      Icono: Hand,
      texto: `La fuente automática no responde: se usa el precio que cargaste el ${desde}.`,
    },
    'falla-automatica': {
      clase: 'bg-error-bg text-error',
      Icono: TriangleAlert,
      texto: `Sin actualizar desde el ${desde}: la fuente automática no responde. Cargá el precio de hoy.`,
    },
    manual: {
      clase: 'bg-crema text-texto-suave',
      Icono: Hand,
      texto: `Se carga a mano · último precio del ${desde}`,
    },
    'manual-viejo': {
      clase: 'bg-pendiente-bg text-pendiente',
      Icono: Hand,
      texto: `Se carga a mano · el último es del ${desde}, conviene actualizarlo.`,
    },
    'sin-precio': {
      clase: 'bg-error-bg text-error',
      Icono: TriangleAlert,
      texto: 'Sin precio: cargalo para poder congelar los montos.',
    },
  }
  const { clase, Icono, texto } = estilos[estado]
  return (
    <p className={`inline-flex w-fit items-start gap-1.5 rounded-control px-2.5 py-1 text-caption font-bold ${clase}`}>
      <Icono size={14} className="mt-0.5 shrink-0" aria-hidden />
      {texto}
    </p>
  )
}
