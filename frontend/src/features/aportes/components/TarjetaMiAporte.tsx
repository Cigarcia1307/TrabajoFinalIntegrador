import { useState } from 'react'
import { CalendarX, Gift } from 'lucide-react'
import { AvatarCumpleanero, Boton, Card, PillEstado } from '../../../components/ui'
import { cantidadConUnidad, formatearARS, formatearFechaCorta, formatearFechaLarga } from '../../../lib/formato'
import { useMiAporte, type DatosMiAporte } from '../hooks/useMiAporte'
import {
  diaHabilAnteriorISO,
  fechaLimitePagoISO,
  necesitaRecordatorio,
  vencioPlazoPago,
} from '../lib/recordatorios'
import { AvisoPago } from './AvisoPago'
import { BotonCopiar } from './BotonCopiar'

/**
 * Vista del participante para UNA colecta (Issue #3).
 * Muestra solo su propio estado — nunca el de otros participantes.
 *
 * Uso: <TarjetaMiAporte colectaId={colecta.id} />
 * Pensada para reutilizarse en Inicio y en el detalle de colecta.
 */
export function TarjetaMiAporte({ colectaId }: { colectaId: string }) {
  const { estado, guardando, responder, avisarTransferencia } = useMiAporte(colectaId)

  if (estado.tipo === 'cargando') {
    return (
      <Card className="animate-pulse" aria-busy="true">
        <div className="h-5 w-40 rounded-full bg-no-participa-bg" />
        <div className="mt-4 h-9 w-32 rounded-full bg-no-participa-bg" />
      </Card>
    )
  }

  if (estado.tipo === 'error') {
    return (
      <Card className="border-2 border-error">
        <p className="flex items-center gap-2 font-bold text-error">
          <PillEstado estado="error" etiqueta="No pudimos cargar tu aporte" />
        </p>
        <p className="mt-2 text-caption text-texto-suave">{estado.mensaje}</p>
      </Card>
    )
  }

  const d = estado.datos

  return (
    <Card ordenEnLaRueda={d.colecta.ordenEnLaRueda} elevada className="flex flex-col gap-5">
      <Encabezado datos={d} />
      {d.aporte === null ? (
        <EsTuCumple nombre={d.colecta.beneficiarioNombre} />
      ) : (
        <>
          {necesitaRecordatorio(d.colecta, d.aporte) && <AvisoPago colecta={d.colecta} aporte={d.aporte} />}
          <Monto datos={d} />
          {d.congelado &&
            d.colecta.estadoColecta === 'en_recaudacion' &&
            !d.aporte.pagado &&
            d.aporte.participa !== false &&
            vencioPlazoPago(d.colecta.fechaCumpleanos) && (
              <p role="status" className="flex gap-2 rounded-control border border-error/30 bg-error-bg p-3 text-caption text-error">
                <CalendarX size={16} className="mt-0.5 shrink-0" aria-hidden />
                <span>
                El plazo sugerido venció el {formatearFechaCorta(fechaLimitePagoISO(d.colecta.fechaCumpleanos))}.
                La colecta sigue abierta: todavía podés transferir y avisarle al recaudador para que registre el pago.
                </span>
              </p>
            )}
          <Estados datos={d} />
          <Acciones datos={d} guardando={guardando} responder={responder} avisarTransferencia={avisarTransferencia} />
        </>
      )}
    </Card>
  )
}

function Encabezado({ datos }: { datos: DatosMiAporte }) {
  return (
    <header className="flex items-center gap-3">
      <AvatarCumpleanero ordenEnLaRueda={datos.colecta.ordenEnLaRueda} nombre={datos.colecta.beneficiarioNombre} tamano="lg" />
      <div>
        <p className="text-caption text-texto-suave">
          {datos.colecta.estadoColecta === 'cerrada' ? 'Colecta cerrada' : 'Colecta'} ·{' '}
          {formatearFechaLarga(datos.colecta.fechaCumpleanos)}
        </p>
        <h2 className="text-h3 font-extrabold">Cumple de {datos.colecta.beneficiarioNombre}</h2>
      </div>
    </header>
  )
}

function Monto({ datos }: { datos: DatosMiAporte }) {
  const { indice } = datos
  if (!indice) {
    return (
      <p className="rounded-control bg-crema p-4 text-caption">
        <span className="font-bold">Todavía no se eligió el índice del año.</span> Cuando cierre la votación vas a ver
        cuánto te toca aportar.
      </p>
    )
  }
  const congeladoDesde = datos.congelado
    ? formatearFechaCorta(diaHabilAnteriorISO(datos.colecta.fechaCumpleanos))
    : null
  const fechaLimite = datos.congelado
    ? formatearFechaCorta(fechaLimitePagoISO(datos.colecta.fechaCumpleanos))
    : null
  return (
    <div>
      <p className="text-caption text-texto-suave">Tu aporte</p>
      <p className="text-monto font-extrabold tabular-nums">{formatearARS(datos.monto)}</p>
      <p className="text-caption text-texto-suave">
        {cantidadConUnidad(datos.cantidadUnidades, indice.unidad, indice.unidadPlural)} de {indice.nombre}
        {datos.fechaEstimacion &&
          ` · estimado con el valor del ${formatearFechaCorta(datos.fechaEstimacion)}; se congela el día hábil anterior al cumple`}
        {congeladoDesde && ` · congelado desde el ${congeladoDesde}`}
        {fechaLimite && ` · plazo sugerido para pagar hasta el ${fechaLimite} (7 días después del cumple)`}
      </p>
    </div>
  )
}

function Estados({ datos }: { datos: DatosMiAporte }) {
  const aporte = datos.aporte!
  if (!datos.congelado && !aporte.pagado && aporte.participa === null) return null
  return (
    <div className="flex flex-wrap gap-2">
      {datos.congelado && <PillEstado estado="congelado" />}
      {aporte.pagado ? (
        <PillEstado
          estado="pagado"
          etiqueta={aporte.fechaPago ? `Pagado el ${formatearFechaCorta(aporte.fechaPago)}` : 'Pagado'}
        />
      ) : aporte.participa === false ? (
        <PillEstado estado="no-participa" />
      ) : aporte.participa === true ? (
        datos.colecta.estadoColecta === 'cerrada' ? (
          <PillEstado estado="error" etiqueta="No pagaste · colecta cerrada" />
        ) : (
          <PillEstado estado="pendiente" />
        )
      ) : null}
    </div>
  )
}

interface AccionesProps {
  datos: DatosMiAporte
  guardando: boolean
  responder: (participa: boolean) => Promise<void>
  avisarTransferencia: (numeroOperacion: string) => Promise<void>
}

function Acciones({ datos, guardando, responder, avisarTransferencia }: AccionesProps) {
  const aporte = datos.aporte!
  if (aporte.pagado) {
    return (
      <p className="text-caption text-texto-suave">
        {datos.recaudador.nombre} confirmó tu pago. Si hay un error, solo la organización lo puede corregir.
      </p>
    )
  }
  if (datos.colecta.estadoColecta === 'cerrada') return null

  // Todavía no respondió
  if (aporte.participa === null) {
    return (
      <div className="flex flex-col gap-3">
        {datos.congelado && <DatosTransferencia datos={datos} />}
        <p className="font-bold">¿Participás de esta colecta?</p>
        <div className="flex flex-col gap-2 sm:flex-row">
          <Boton onClick={() => responder(true)} disabled={guardando} anchoCompleto>
            Sí, participo
          </Boton>
          <Boton variante="secundario" onClick={() => responder(false)} disabled={guardando} anchoCompleto>
            Esta vez no
          </Boton>
        </div>
      </div>
    )
  }

  // Decidió no participar
  if (aporte.participa === false) {
    return (
      <Boton variante="texto" onClick={() => responder(true)} disabled={guardando} className="-ml-2 self-start">
        Cambié de idea, quiero participar
      </Boton>
    )
  }

  // Participa y todavía no pagó: datos para transferir y avisar que transfirió
  return (
    <div className="flex flex-col gap-3">
      {aporte.pagoAnuladoEl && (
        <p role="status" className="rounded-control border border-error/30 bg-error-bg p-3 text-caption text-error">
          <strong>La organización anuló tu pago el {formatearFechaCorta(aporte.pagoAnuladoEl)}.</strong> Si ya habías
          transferido, hablá con ella.
        </p>
      )}
      <DatosTransferencia datos={datos} />
      {datos.congelado &&
        (aporte.transferenciaInformadaEl ? (
          <p className="rounded-control bg-pendiente-bg p-3 text-caption text-pendiente">
            <strong>Avisaste que transferiste el {formatearFechaCorta(aporte.transferenciaInformadaEl)}</strong>
            {aporte.numeroOperacion && ` (operación ${aporte.numeroOperacion})`}. Falta que {datos.recaudador.nombre} lo
            confirme.
          </p>
        ) : (
          <AvisarTransferencia guardando={guardando} onAvisar={avisarTransferencia} />
        ))}
      <p className="text-caption text-texto-suave">
        Cuando {datos.recaudador.nombre} reciba tu transferencia, la confirma y tu aporte queda como pagado.
      </p>
      <Boton variante="texto" onClick={() => responder(false)} disabled={guardando} className="-ml-2 self-start">
        Esta vez no participo
      </Boton>
    </div>
  )
}

/** "Ya transferí", con el número de operación opcional. El recaudador después lo confirma. */
function AvisarTransferencia({
  guardando,
  onAvisar,
}: {
  guardando: boolean
  onAvisar: (numeroOperacion: string) => Promise<void>
}) {
  const [numero, setNumero] = useState('')
  return (
    <form
      className="flex flex-col gap-2"
      onSubmit={(e) => {
        e.preventDefault()
        void onAvisar(numero)
      }}
    >
      <label className="flex flex-col gap-1 text-caption font-bold">
        Número de operación (opcional)
        <input
          value={numero}
          onChange={(e) => setNumero(e.target.value)}
          maxLength={40}
          inputMode="numeric"
          placeholder="Lo ves en el comprobante de tu banco"
          className="min-h-11 rounded-control border border-borde-control bg-superficie px-3 font-normal"
        />
      </label>
      <Boton type="submit" disabled={guardando} className="w-full sm:w-fit">
        {guardando ? 'Avisando…' : 'Ya transferí'}
      </Boton>
    </form>
  )
}

function DatosTransferencia({ datos }: { datos: DatosMiAporte }) {
  const { recaudador } = datos
  return (
    <div className="@container">
      <div className="flex flex-col items-start gap-3 rounded-control bg-crema p-4 @md:flex-row @md:items-center @md:justify-between">
        <div className="min-w-0">
          <p className="text-caption text-texto-suave">
            Transferile a {recaudador.nombre} {recaudador.apellido.charAt(0)}. (recaudador/a)
          </p>
          <p className="font-bold break-words">{recaudador.cbuAlias}</p>
        </div>
        <BotonCopiar texto={recaudador.cbuAlias} etiqueta="Copiar alias" />
      </div>
    </div>
  )
}

function EsTuCumple({ nombre }: { nombre: string }) {
  return (
    <div className="flex items-start gap-3 rounded-control bg-crema p-4">
      <Gift size={22} className="mt-0.5 shrink-0" aria-hidden />
      <p>
        <span className="font-bold">¡Es el cumple de {nombre}!</span> En esta colecta no aportás: el grupo junta para
        su regalo.
      </p>
    </div>
  )
}
