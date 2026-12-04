// Módulo 3 · Colectas (Cintia)
import type { CicloLectivo, Colecta, RuedaDelAnio } from '../types/api'
import { USAR_MOCKS } from './config'
import { ErrorApi, noEncontrado } from './errores'
import { api } from './http'
import { ciclos, colectas, IDS, participantes, type ColectaConAportes } from './mocks/datos'
import { responder } from './mocks/simular'

/** La API de colectas no expone los aportes: esos se piden aparte (Módulo 6). */
function sinAportes(colecta: ColectaConAportes): Colecta {
  const copia: Partial<ColectaConAportes> = { ...colecta }
  delete copia.aportes
  return copia as Colecta
}

/** GET /api/ciclos */
export async function listarCiclos(): Promise<CicloLectivo[]> {
  if (!USAR_MOCKS) return api.get('/api/ciclos')
  return responder(ciclos)
}

/** GET /api/colectas?ciclo=2026 — ordenadas por su lugar en la rueda. */
export async function listarColectas(ciclo: number): Promise<Colecta[]> {
  if (!USAR_MOCKS) return api.get(`/api/colectas?ciclo=${ciclo}`)
  return responder(
    colectas
      .filter((c) => c.cicloLectivo === ciclo && c.activo)
      .sort((a, b) => a.ordenEnLaRueda - b.ordenEnLaRueda)
      .map(sinAportes),
  )
}

/** GET /api/colectas/{id} */
export async function obtenerColecta(id: string): Promise<Colecta> {
  if (!USAR_MOCKS) return api.get(`/api/colectas/${id}`)
  const c = colectas.find((x) => x.id === id)
  if (!c) throw noEncontrado('Colecta')
  return responder(sinAportes(c))
}

/** GET /api/colectas/{id}/recaudador — devuelve el id del recaudador. */
export async function obtenerRecaudadorId(colectaId: string): Promise<string> {
  if (!USAR_MOCKS) return api.get(`/api/colectas/${colectaId}/recaudador`)
  const c = colectas.find((x) => x.id === colectaId)
  if (!c) throw noEncontrado('Colecta')
  return responder(c.recaudadorId)
}

// ── Rueda del año (solo la organizadora) ────────────────────────────────────

/** GET /api/ciclos/{anio}/rueda — la rueda real, o una vista previa con el voluntario elegido. */
export async function obtenerRueda(anio: number, voluntarioId?: string): Promise<RuedaDelAnio> {
  if (!USAR_MOCKS) {
    const consulta = voluntarioId ? `?voluntarioId=${encodeURIComponent(voluntarioId)}` : ''
    return api.get(`/api/ciclos/${anio}/rueda${consulta}`)
  }
  return responder(ruedaMock(anio, voluntarioId))
}

/** POST /api/ciclos/{anio}?primerVoluntarioId= — arma la rueda. Solo una vez por ciclo. */
export async function armarRueda(anio: number, primerVoluntarioId: string): Promise<void> {
  if (!USAR_MOCKS) {
    return api.post(`/api/ciclos/${anio}?primerVoluntarioId=${encodeURIComponent(primerVoluntarioId)}`, {})
  }
  ruedaMockArmada = true
  return responder(undefined)
}

/** PUT /api/ciclos/{anio}/rueda/voluntario?participanteId= — con la rueda armada y sin cobros. */
export async function cambiarVoluntarioRueda(anio: number, participanteId: string): Promise<void> {
  if (!USAR_MOCKS) {
    return api.put(`/api/ciclos/${anio}/rueda/voluntario?participanteId=${encodeURIComponent(participanteId)}`)
  }
  if (!ruedaMockArmada) {
    throw new ErrorApi(409, 'Las colectas ya empezaron a cobrarse: el voluntario ya no se puede cambiar')
  }
  return responder(undefined)
}

/**
 * Mocks: con localStorage colectaapp.escenarioRueda = 'sin-rueda' se ve la vista previa
 * (como si la organizadora todavía no hubiera armado la rueda).
 */
let ruedaMockArmada = false

function escenarioSinRueda(): boolean {
  try {
    return localStorage.getItem('colectaapp.escenarioRueda') === 'sin-rueda'
  } catch {
    return false
  }
}

function ruedaMock(anio: number, voluntarioId?: string): RuedaDelAnio {
  const activos = participantes.filter((p) => p.activo)
  const nombre = (id: string | null) => {
    const p = participantes.find((x) => x.id === id)
    return p ? `${p.nombre} ${p.apellido}` : null
  }
  const voluntarios = [
    { participanteId: IDS.maria, nombre: nombre(IDS.maria) ?? '', rol: 'TITULAR' as const },
    { participanteId: IDS.carlos, nombre: nombre(IDS.carlos) ?? '', rol: 'SUPLENTE' as const },
  ]
  const base = {
    anio,
    voluntarios,
    familias: activos.map((p) => ({ participanteId: p.id, nombre: `${p.nombre} ${p.apellido}` })),
    familiasSinHijos: activos.filter((p) => p.hijos.length === 0).map((p) => `${p.nombre} ${p.apellido}`),
  }

  const armadas = colectas.filter((c) => c.cicloLectivo === anio && c.activo)
  if (armadas.length > 0 && (!escenarioSinRueda() || ruedaMockArmada)) {
    const ordenadas = [...armadas].sort((a, b) => a.ordenEnLaRueda - b.ordenEnLaRueda)
    return {
      ...base,
      generada: true,
      // Recién armada en esta sesión de prueba: todavía no se cobró nada.
      sePuedeCambiarVoluntario: ruedaMockArmada,
      voluntarioId: ordenadas[0].recaudadorId,
      colectas: ordenadas.map((c, i) => ({
        orden: c.ordenEnLaRueda,
        beneficiarioNombre: c.beneficiarioNombre,
        fechaCumpleanos: c.fechaCumpleanos,
        padreId: c.padreId,
        padreNombre: nombre(c.padreId) ?? 'Familia',
        recaudadorId: c.recaudadorId,
        recaudadorNombre: nombre(c.recaudadorId),
        esPrimeraVoluntaria: c.esPrimeraVoluntaria,
        turnoCedido: i > 0 && c.recaudadorId !== ordenadas[i - 1].padreId,
      })),
    }
  }

  // Vista previa: misma regla que AsignacionRecaudadorService.java.
  const elegido = voluntarioId ?? voluntarios[0]?.participanteId ?? null
  const cumples = activos
    .flatMap((p) => p.hijos.map((h) => ({ padreId: p.id, nombre: h.nombre, fecha: h.fechaNacimiento })))
    .sort((a, b) => a.fecha.slice(5).localeCompare(b.fecha.slice(5)) || a.nombre.localeCompare(b.nombre))
  const padres = cumples.map((c) => c.padreId)
  const recaudadores: (string | null)[] = padres.map((_, i) => (i === 0 ? elegido : padres[i - 1]))
  let cedido = -1
  const ultima = padres[padres.length - 1]
  if (elegido && padres.length > 1 && ultima !== elegido && !recaudadores.includes(ultima)) {
    cedido = recaudadores.findIndex((r, i) => i > 0 && r === elegido)
    if (cedido > 0) recaudadores[cedido] = ultima
  }

  return {
    ...base,
    generada: false,
    sePuedeCambiarVoluntario: false,
    voluntarioId: elegido,
    colectas: cumples.map((c, i) => ({
      orden: i + 1,
      beneficiarioNombre: c.nombre,
      fechaCumpleanos: `${anio}${c.fecha.slice(4)}`,
      padreId: c.padreId,
      padreNombre: nombre(c.padreId) ?? 'Familia',
      recaudadorId: recaudadores[i],
      recaudadorNombre: nombre(recaudadores[i]),
      esPrimeraVoluntaria: i === 0,
      turnoCedido: i === cedido,
    })),
  }
}
