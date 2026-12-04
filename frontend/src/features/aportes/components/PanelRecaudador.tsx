import { useState } from 'react'
import { Lock, MessageCircle } from 'lucide-react'
import { AvatarCumpleanero, Boton, Card, PillEstado, type Estado } from '../../../components/ui'
import { formatearARS, formatearFechaCorta, formatearFechaLarga } from '../../../lib/formato'
import type { Aporte, Colecta } from '../../../types/api'
import { useRecaudacion, type FilaAporte } from '../hooks/useRecaudacion'
import {
  DIAS_HASTA_EL_CIERRE,
  fechaCierreAutomaticoISO,
  fechaLimitePagoISO,
  mensajeIndividual,
  mensajeParaGrupo,
  vencioPlazoPago,
} from '../lib/recordatorios'
import { BotonCopiar } from './BotonCopiar'
import { ResumenRecaudacion } from './ResumenRecaudacion'

function estadoDe(a: Aporte, cerrada: boolean): { estado: Estado; etiqueta: string } {
  if (a.pagado) return { estado: 'pagado', etiqueta: a.fechaPago ? `Pagó el ${formatearFechaCorta(a.fechaPago)}` : 'Pagó' }
  if (a.participa === true) return cerrada ? { estado: 'error', etiqueta: 'No pagó' } : { estado: 'pendiente', etiqueta: 'Pendiente' }
  if (a.participa === false) return { estado: 'no-participa', etiqueta: 'No participa' }
  return { estado: 'pendiente', etiqueta: 'Sin responder' }
}

/**
 * Vista del recaudador para UNA colecta (Issue #3): resumen + estado de todos.
 * Solo se muestra al recaudador de esa colecta; el backend lo exige igual.
 *
 * Uso: <PanelRecaudador colectaId={colecta.id} />
 */
export function PanelRecaudador({ colectaId }: { colectaId: string }) {
  const { estado, guardandoId, errorAccion, marcarPago, cerrar } = useRecaudacion(colectaId)

  if (estado.tipo === 'cargando') {
    return <Card className="h-64 animate-pulse" aria-busy="true" />
  }
  if (estado.tipo === 'error') {
    return (
      <Card className="border-2 border-error">
        <PillEstado estado="error" etiqueta="No pudimos cargar la colecta" />
        <p className="mt-2 text-caption text-texto-suave">{estado.mensaje}</p>
      </Card>
    )
  }

  const { colecta, resumen, filas, congelado, recaudador, indice } = estado.datos
  const abierta = colecta.estadoColecta === 'en_recaudacion'
  // Recordatorios: solo con el monto congelado, la colecta abierta y alguien que falte.
  const datosMensaje = recaudador ? { colecta, recaudador, indice } : null
  const hayFaltantes = filas.some(({ aporte }) => esFaltante(aporte))
  const puedeRecordar = abierta && congelado && datosMensaje !== null && hayFaltantes
  const fechaLimite = congelado ? fechaLimitePagoISO(colecta.fechaCumpleanos) : null
  const plazoVencido = congelado && vencioPlazoPago(colecta.fechaCumpleanos)

  return (
    <Card ordenEnLaRueda={colecta.ordenEnLaRueda} elevada className="flex flex-col gap-6">
      <header className="flex items-center gap-3">
        <AvatarCumpleanero ordenEnLaRueda={colecta.ordenEnLaRueda} nombre={colecta.beneficiarioNombre} tamano="lg" />
        <div>
          <p className="text-caption text-texto-suave">
            Recaudás vos · {formatearFechaLarga(colecta.fechaCumpleanos)}
            {congelado && ` · ${formatearARS(colecta.montoIndividualPesos)} por persona`}
          </p>
          <h2 className="text-h3 font-extrabold">Cumple de {colecta.beneficiarioNombre}</h2>
        </div>
      </header>

      {fechaLimite && (
        <p
          role={plazoVencido ? 'status' : undefined}
          className={
            plazoVencido
              ? 'rounded-control bg-pendiente-bg p-3 text-caption text-pendiente'
              : 'text-caption text-texto-suave'
          }
        >
          Plazo sugerido para pagar: hasta el {formatearFechaCorta(fechaLimite)} (7 días después del cumpleaños).
          {plazoVencido &&
            (abierta
              ? ' El plazo venció, pero la colecta sigue abierta y podés seguir registrando pagos.'
              : ' El plazo venció y la colecta está cerrada.')}
        </p>
      )}

      <div className="grid gap-8 xl:grid-cols-2">
        <div className="flex flex-col gap-6">
          <ResumenRecaudacion resumen={resumen} congelado={congelado} />
          {puedeRecordar && <RecordatorioGrupo texto={mensajeParaGrupo(datosMensaje)} />}
          <CierreColecta colecta={colecta} congelado={congelado} onCerrar={cerrar} />
        </div>

        <section aria-label="Estado de cada participante">
      {errorAccion && (
        <p role="alert" className="mb-3 rounded-control border-2 border-error p-3 text-caption text-error">
          {errorAccion}
        </p>
      )}
        <h3 className="mb-2 font-extrabold">Participantes</h3>
        <ul className="divide-y divide-borde">
          {filas.map((fila) => (
            <FilaParticipante
              key={fila.aporte.padreId}
              fila={fila}
              cerrada={!abierta}
              puedeMarcar={abierta && congelado}
              mensaje={
                puedeRecordar && fila.participante && esFaltante(fila.aporte)
                  ? mensajeIndividual(datosMensaje, fila.participante, fila.aporte)
                  : null
              }
              guardando={guardandoId === fila.aporte.padreId}
              onMarcar={(pagado) => marcarPago(fila.aporte.padreId, pagado)}
            />
          ))}
        </ul>
        </section>
      </div>
    </Card>
  )
}

const MOTIVO_CIERRE: Record<string, string> = {
  todos_pagaron: 'se cerró sola porque pagaron todos',
  plazo: `se cerró sola a los ${DIAS_HASTA_EL_CIERRE} días del cumple`,
  recaudador: 'la cerraste vos',
}

/**
 * Cierre de la colecta. Abierta: cuándo se cierra sola y el botón para cerrarla antes.
 * Cerrada: cuándo y por qué se cerró.
 */
function CierreColecta({
  colecta,
  congelado,
  onCerrar,
}: {
  colecta: Colecta
  congelado: boolean
  onCerrar: () => Promise<boolean>
}) {
  const [confirmando, setConfirmando] = useState(false)
  const [cerrando, setCerrando] = useState(false)

  if (colecta.estadoColecta === 'cerrada') {
    return (
      <p className="flex items-start gap-2 rounded-control bg-no-participa-bg p-3 text-caption text-tinta">
        <Lock size={16} className="mt-0.5 shrink-0" aria-hidden />
        <span>
          <strong>Colecta cerrada</strong>
          {colecta.fechaCierre && ` el ${formatearFechaCorta(colecta.fechaCierre)}`}
          {colecta.motivoCierre && `: ${MOTIVO_CIERRE[colecta.motivoCierre]}`}. Ya no se registran pagos.
        </span>
      </p>
    )
  }
  if (!congelado) return null

  return (
    <section aria-labelledby="titulo-cierre" className="flex flex-col gap-3 rounded-control border border-borde p-4">
      <div>
        <h3 id="titulo-cierre" className="flex items-center gap-2 font-extrabold">
          <Lock size={16} aria-hidden />
          Cerrar la colecta
        </h3>
        <p className="text-caption text-texto-suave">
          Se cierra sola cuando pagan todos, o el {formatearFechaCorta(fechaCierreAutomaticoISO(colecta.fechaCumpleanos))}
          {' '}aunque falten pagos. Si ya compraste el regalo, podés cerrarla ahora.
        </p>
      </div>
      {!confirmando ? (
        <Boton variante="secundario" className="w-full sm:w-fit" onClick={() => setConfirmando(true)}>
          Cerrar colecta
        </Boton>
      ) : (
        <div className="flex flex-col gap-3 rounded-control bg-crema p-3">
          <p className="text-caption">
            <strong>¿Cerrás la colecta?</strong> Quien participaba y no pagó queda registrado como "No pagó", y quien no
            respondió, como que no participó. Después no se pueden registrar más pagos.
          </p>
          <div className="flex flex-wrap gap-2">
            <Boton
              disabled={cerrando}
              onClick={async () => {
                setCerrando(true)
                const ok = await onCerrar()
                setCerrando(false)
                if (ok) setConfirmando(false)
              }}
            >
              {cerrando ? 'Cerrando…' : 'Sí, cerrar'}
            </Boton>
            <Boton variante="secundario" disabled={cerrando} onClick={() => setConfirmando(false)}>
              Cancelar
            </Boton>
          </div>
        </div>
      )}
    </section>
  )
}

/** Le falta pagar o responder (y no dijo que no participa). */
const esFaltante = (a: Aporte) => !a.pagado && a.participa !== false

/**
 * Recordatorio listo para pegar en el grupo de WhatsApp.
 * No nombra a nadie: quién no pagó solo lo sabe el recaudador (regla de visibilidad).
 */
function RecordatorioGrupo({ texto }: { texto: string }) {
  return (
    <section
      aria-labelledby="titulo-recordatorio"
      className="flex flex-col gap-3 rounded-control border border-confeti-lila/60 bg-confeti-lila/15 p-4"
    >
      <div>
        <h3 id="titulo-recordatorio" className="flex items-center gap-2 font-extrabold">
          <span className="flex size-8 shrink-0 items-center justify-center rounded-full bg-confeti-lila/40">
            <MessageCircle size={16} aria-hidden />
          </span>
          Recordatorio para el grupo
        </h3>
        <p className="text-caption text-texto-suave">
          No incluye nombres: quién falta lo ves solo vos. Para escribirle a alguien por privado, usá el mensaje de cada
          participante.
        </p>
      </div>
      <p className="whitespace-pre-line rounded-control bg-superficie p-3 text-caption">{texto}</p>
      <BotonCopiar texto={texto} etiqueta="Copiar para WhatsApp" />
    </section>
  )
}

interface FilaProps {
  fila: FilaAporte
  cerrada: boolean
  puedeMarcar: boolean
  /** Recordatorio individual para copiar, o null si no corresponde. */
  mensaje: string | null
  guardando: boolean
  onMarcar: (pagado: boolean) => void
}

function FilaParticipante({ fila, cerrada, puedeMarcar, mensaje, guardando, onMarcar }: FilaProps) {
  const { aporte, participante } = fila
  const { estado, etiqueta } = estadoDe(aporte, cerrada)
  const nombre = participante ? `${participante.nombre} ${participante.apellido}` : 'Participante'
  const [confirmandoPago, setConfirmandoPago] = useState(false)

  // Confirmar un pago pide un paso más: una vez confirmado, solo la organización lo puede anular.
  if (confirmandoPago) {
    return (
      <li className="flex flex-col gap-3 py-3" role="group" aria-label={`Confirmar el pago de ${nombre}`}>
        <p className="rounded-control bg-pendiente-bg p-3 text-caption text-pendiente">
          <span className="font-bold">¿Te llegó la transferencia de {nombre}?</span> Una vez confirmado, el pago queda
          registrado y solo la organización lo puede anular.
        </p>
        <div className="flex flex-wrap gap-2">
          <Boton
            onClick={() => {
              setConfirmandoPago(false)
              onMarcar(true)
            }}
            className="min-h-11 text-caption"
          >
            Sí, me llegó
          </Boton>
          <Boton variante="texto" onClick={() => setConfirmandoPago(false)} className="text-caption">
            Cancelar
          </Boton>
        </div>
      </li>
    )
  }

  return (
    <li className="grid grid-cols-[minmax(0,1fr)_auto] items-center gap-3 py-3">
      <div className="flex flex-col items-start gap-1">
        <span className="font-bold">{nombre}</span>
        <PillEstado estado={estado} etiqueta={etiqueta} />
        {!aporte.pagado && aporte.transferenciaInformadaEl && (
          <span className="text-caption font-bold text-pendiente">
            Avisó que transfirió el {formatearFechaCorta(aporte.transferenciaInformadaEl)}
            {aporte.numeroOperacion && ` · operación ${aporte.numeroOperacion}`}
          </span>
        )}
        {mensaje && <BotonCopiar texto={mensaje} etiqueta="Copiar recordatorio" variante="texto" />}
      </div>
      {puedeMarcar && aporte.participa !== false && !aporte.pagado && (
        <Boton
          variante={aporte.transferenciaInformadaEl ? 'primario' : 'secundario'}
          onClick={() => setConfirmandoPago(true)}
          disabled={guardando}
          className="min-h-11 whitespace-nowrap text-caption"
        >
          {guardando ? 'Guardando…' : 'Confirmar pago'}
        </Boton>
      )}
    </li>
  )
}
