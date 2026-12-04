/**
 * Lógica de la checklist de primeros pasos (ver components/PrimerosPasos.tsx):
 * qué pasos ve cada rol y en qué estado está cada uno según la situación del grupo.
 */

export type EstadoPaso = 'hecho' | 'pendiente' | 'esperando'

export interface Paso {
  titulo: string
  descripcion: string
  estado: EstadoPaso
  /** Pantalla a la que lleva el paso (si se puede hacer ahora). */
  ruta?: string
  accion?: string
}

/** Lo que la app ya sabe de la persona y del grupo. */
export interface SituacionGrupo {
  esAdministrador: boolean
  tieneHijos: boolean
  cantidadParticipantes: number
  votacionAbierta: boolean
  yaVoto: boolean
  indiceElegido: boolean
  ruedaGenerada: boolean
}

export function calcularPasos(s: SituacionGrupo): Paso[] {
  if (s.esAdministrador) {
    return [
      {
        // La organizadora también es una familia del grado: su hijo también tiene colecta.
        titulo: 'Cargá a tu hijo o hija',
        descripcion: 'Vos también sos una familia del grado: con su fecha de cumpleaños entra en la rueda.',
        estado: s.tieneHijos ? 'hecho' : 'pendiente',
        ruta: '/mis-hijos',
        accion: 'Cargar',
      },
      {
        titulo: 'Invitá a las familias',
        descripcion: 'Generá un código para cada familia y mandáselo por WhatsApp.',
        estado: s.cantidadParticipantes > 1 ? 'hecho' : 'pendiente',
        ruta: '/perfil',
        accion: 'Invitar',
      },
      {
        titulo: 'Abrí la votación del índice',
        descripcion: 'Definí cuánto vale el regalo en litros de nafta, dólares y cajitas felices, y las familias votan.',
        estado: s.votacionAbierta || s.indiceElegido ? 'hecho' : 'pendiente',
        ruta: '/indice',
        accion: 'Abrir votación',
      },
      {
        titulo: 'Cerrá la votación',
        descripcion: s.votacionAbierta || s.indiceElegido
          ? 'Cuando hayan votado las familias, cerrala: el índice queda fijo todo el año.'
          : 'Primero abrí la votación.',
        estado: s.indiceElegido ? 'hecho' : s.votacionAbierta ? 'pendiente' : 'esperando',
        ruta: '/indice',
        accion: 'Ver votación',
      },
      {
        titulo: 'Armá la rueda del año',
        descripcion: s.ruedaGenerada
          ? 'La rueda está en marcha.'
          : 'Con las familias y sus hijos cargados, elegí quién recauda el primer cumple y se arma una colecta por cada cumple.',
        estado: s.ruedaGenerada ? 'hecho' : 'pendiente',
        ruta: '/rueda',
        accion: 'Armar la rueda',
      },
    ]
  }

  return [
    {
      titulo: 'Cargá a tu hijo o hija',
      descripcion: 'Con su fecha de cumpleaños: así entra en la rueda.',
      estado: s.tieneHijos ? 'hecho' : 'pendiente',
      ruta: '/mis-hijos',
      accion: 'Cargar',
    },
    {
      // Si llegó cuando la votación ya había cerrado, no votó: se le cuenta lo que eligió el grupo.
      titulo: s.indiceElegido && !s.yaVoto
        ? 'El grupo ya eligió con qué se mide el regalo'
        : 'Votá con qué se mide el regalo',
      descripcion: s.indiceElegido && !s.yaVoto
        ? 'Lo ves en Índice: así el monto se ajusta solo con la inflación.'
        : s.indiceElegido || s.yaVoto || s.votacionAbierta
        ? 'Litros de nafta, dólares o cajitas felices: así el monto se ajusta solo con la inflación.'
        : 'La organizadora todavía no abrió la votación. Te va a aparecer acá.',
      estado: s.indiceElegido || s.yaVoto ? 'hecho' : s.votacionAbierta ? 'pendiente' : 'esperando',
      ruta: '/indice',
      accion: 'Votar',
    },
    {
      titulo: 'Mirá lo que te toca en cada cumple',
      descripcion: s.ruedaGenerada
        ? 'En Mis aportes ves cuánto poner y a quién transferirle.'
        : 'Cuando la organizadora arme la rueda del año, vas a ver cuánto poner y a quién transferirle.',
      estado: s.ruedaGenerada ? 'hecho' : 'esperando',
      ruta: '/aportes',
      accion: 'Ver',
    },
  ]
}
