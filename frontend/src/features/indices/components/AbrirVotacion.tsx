import { useState } from 'react'
import { Boton, Card } from '../../../components/ui'
import type { IndiceId, OpcionIndice } from '../../../types/api'
import type { DatosIndices } from '../hooks/useIndices'
import { textoPesosHoy } from '../lib/opciones'

interface Props {
  datos: DatosIndices
  enviando: boolean
  onAbrir: (opciones: OpcionIndice[]) => Promise<boolean>
}

type Borrador = Record<IndiceId, string>

/**
 * Solo ADMINISTRADOR y solo si el ciclo todavía no tiene votación: abre LA votación del año.
 * Los índices son los 3 del sistema y entran siempre todos: la organizadora solo define
 * cuánto vale el regalo en cada uno (la cantidad de unidades).
 */
export function AbrirVotacion({ datos, enviando, onAbrir }: Props) {
  const [abierto, setAbierto] = useState(false)
  const [borrador, setBorrador] = useState<Borrador>(() => borradorInicial(datos))

  if (!abierto) {
    return (
      <Card className="flex flex-col items-start gap-3">
        <h2 className="text-h3 font-extrabold">Votación del índice del año</h2>
        <p className="text-texto-suave">
          Las familias votan en qué se mide el regalo del año: litros de nafta, dólares o cajitas felices. Vos definís
          cuánto vale el regalo en cada uno. Hay una sola votación por año, su resultado no cambia durante el ciclo y
          tiene que cerrar antes del primer cumple.
        </p>
        <Boton onClick={() => setAbierto(true)}>Armar la votación</Boton>
      </Card>
    )
  }

  const opciones: OpcionIndice[] = datos.catalogo.map((i) => ({
    indice: i.id,
    cantidadUnidades: Number(borrador[i.id]),
  }))
  const valida = opciones.every((o) => Number.isFinite(o.cantidadUnidades) && o.cantidadUnidades > 0)

  return (
    <Card elevada>
      <form
        className="flex flex-col gap-5"
        onSubmit={async (e) => {
          e.preventDefault()
          if (valida && (await onAbrir(opciones))) setAbierto(false)
        }}
      >
        <header>
          <h2 className="text-h3 font-extrabold">Votación del índice del año</h2>
          <p className="text-caption text-texto-suave">
            ¿Cuánto vale el regalo en cada índice? Es lo que pone cada familia en cada cumple. Debajo ves cuánto es hoy
            en pesos.
          </p>
        </header>

        <fieldset className="flex flex-col gap-3">
          <legend className="sr-only">Opciones de la votación</legend>
          {datos.catalogo.map((indice) => {
            const cantidad = Number(borrador[indice.id])
            const idInput = `cantidad-${indice.id}`
            return (
              <div
                key={indice.id}
                className="grid grid-cols-1 items-center gap-x-3 gap-y-2 rounded-control border-2 border-borde p-3 sm:grid-cols-[minmax(0,1fr)_auto]"
              >
                <p className="font-bold">{indice.nombre}</p>
                <div className="flex items-center gap-2">
                  <label htmlFor={idInput} className="sr-only">
                    Cantidad de {indice.unidadPlural}
                  </label>
                  <input
                    id={idInput}
                    type="number"
                    inputMode="decimal"
                    min={0.5}
                    step={0.5}
                    value={borrador[indice.id]}
                    onChange={(e) => setBorrador({ ...borrador, [indice.id]: e.target.value })}
                    className="h-11 w-20 rounded-control border-2 border-borde-control bg-superficie px-3 tabular-nums"
                  />
                  <span className="w-16 text-caption">{cantidad === 1 ? indice.unidad : indice.unidadPlural}</span>
                </div>
                {cantidad > 0 && (
                  <p className="text-caption text-texto-suave tabular-nums sm:col-span-2">
                    {textoPesosHoy({ indice: indice.id, cantidadUnidades: cantidad }, datos.cotizaciones)}
                  </p>
                )}
              </div>
            )
          })}
        </fieldset>

        {!valida && (
          <p className="text-caption text-texto-suave">
            Cada índice necesita una cantidad mayor a 0.
          </p>
        )}

        <div className="flex flex-wrap gap-2">
          <Boton type="submit" disabled={!valida || enviando}>
            {enviando ? 'Abriendo…' : 'Abrir votación'}
          </Boton>
          <Boton variante="texto" onClick={() => setAbierto(false)}>
            Cancelar
          </Boton>
        </div>
      </form>
    </Card>
  )
}

/**
 * Cantidades sugeridas para arrancar; la organizadora las ajusta.
 * Valen parecido hoy (unos $15.000 cada una), así el voto es sobre en qué se mide el regalo
 * y no sobre cuánto cuesta.
 */
const CANTIDAD_SUGERIDA: Record<IndiceId, number> = { nafta_ypf: 10, dolar_mep: 10, cajita_feliz: 1 }

/** Arranca con la cantidad sugerida para cada índice. */
function borradorInicial(datos: DatosIndices): Borrador {
  return Object.fromEntries(datos.catalogo.map((i) => [i.id, String(CANTIDAD_SUGERIDA[i.id] ?? 1)])) as Borrador
}
