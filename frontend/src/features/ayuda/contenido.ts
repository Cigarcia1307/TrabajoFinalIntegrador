/**
 * Textos de ayuda de ColectaApp: la idea, los roles y el año.
 *
 * Un solo lugar para la bienvenida (primer ingreso) y la página "¿Cómo funciona?",
 * así las dos dicen siempre lo mismo. Lenguaje simple, para cualquier familia.
 */

export type ColorConfeti = 'mostaza' | 'turquesa' | 'coral' | 'lila' | 'cielo'

/** Para quién es la app: se muestra junto a la idea, en la bienvenida y en el manual. */
export const PARA_QUIEN =
  'Para las familias de un mismo grado de la escuela, de primer grado a fin de la secundaria (de 6 a 18 años).'

/** Versión corta, para etiquetas. */
export const PARA_QUIEN_CORTO = 'Para grados de primaria y secundaria · de 6 a 18 años'

export const IDEA_EN_UNA_FRASE =
  'En cada cumple todas las familias ponen lo mismo, recauda la familia del cumple anterior y el monto se ajusta solo con la inflación.'

export interface PuntoIdea {
  titulo: string
  texto: string
  color: ColorConfeti
}

export const IDEA: PuntoIdea[] = [
  {
    titulo: 'Una colecta por cada cumple',
    texto: 'Cada chico del grado tiene su colecta. Todas juntas, ordenadas por fecha, forman la rueda del año.',
    color: 'mostaza',
  },
  {
    titulo: 'Todos ponen lo mismo',
    texto:
      'El monto no se fija en pesos sino en algo que sube con los precios: litros de nafta, dólares o cajitas felices. Así el regalo de diciembre vale lo mismo que el de marzo.',
    color: 'turquesa',
  },
  {
    titulo: 'La organización se reparte',
    texto:
      'Cada colecta la junta la familia del cumple anterior: te festejaron, ahora festejás vos al siguiente. Nadie carga con todo el año.',
    color: 'coral',
  },
]

export interface Rol {
  id: 'organizadora' | 'familia' | 'recaudadora' | 'voluntaria'
  nombre: string
  quien: string
  porQue: string
  hace: string[]
  color: ColorConfeti
}

export const ROLES: Rol[] = [
  {
    id: 'familia',
    nombre: 'Familia',
    quien: 'Todas las familias del grado.',
    porQue: 'Son las que tienen hijos en la rueda y ponen para cada regalo.',
    hace: [
      'Se registra con el código que le manda la organización.',
      'Carga a su hijo o hija con la fecha de cumple.',
      'Vota en qué se mide el regalo.',
      'En cada cumple ve cuánto le toca y le transfiere al recaudador.',
    ],
    color: 'mostaza',
  },
  {
    id: 'recaudadora',
    nombre: 'Recaudador/a',
    quien: 'Te toca una vez en el año: en el cumple que viene justo después del de tu hijo.',
    porQue: 'Alguien tiene que recibir la plata de cada colecta y comprar el regalo.',
    hace: [
      'Ve quién pagó, quién falta y cuánto se juntó.',
      'Marca cada aporte como pagado cuando le llega la transferencia.',
      'Con lo juntado, compra el regalo.',
    ],
    color: 'coral',
  },
  {
    id: 'voluntaria',
    nombre: 'Voluntario/a',
    quien: 'Dos familias que se ofrecen antes de que se arme la rueda: titular y suplente.',
    porQue: 'El primer cumple del año no tiene un cumple anterior: alguien tiene que juntar esa colecta.',
    hace: [
      'Se postula desde "Quiero ser voluntario": la primera familia queda como titular y la segunda, como suplente.',
      'El titular recauda la primera colecta del año.',
      'El suplente la recauda si el titular no puede.',
    ],
    color: 'lila',
  },
  {
    id: 'organizadora',
    nombre: 'Organizador/a',
    quien: 'Una persona por grado, por ejemplo quien hace de delegada. También es una familia más.',
    porQue: 'Alguien tiene que arrancar el año y resolver los casos especiales.',
    hace: [
      'Invita a cada familia con un código.',
      'Abre y cierra la votación de en qué se mide el regalo.',
      'Arma la rueda del año y elige qué familia voluntaria recauda el primer cumple.',
      'Aprueba los cambios de fecha de cumple.',
      'Cuida los precios en Índice: carga la Cajita Feliz y, si el dólar o la nafta dicen "Sin actualizar", carga el precio antes de cada cumple.',
    ],
    color: 'turquesa',
  },
]

export interface Momento {
  cuando: string
  titulo: string
  texto: string
  color: ColorConfeti
}

export const ANIO: Momento[] = [
  {
    cuando: 'Al empezar',
    titulo: 'Se arma el grupo',
    texto: 'La organización invita a las familias, cada una carga a sus hijos y se vota en qué se mide el regalo.',
    color: 'turquesa',
  },
  {
    cuando: 'Antes de cada cumple',
    titulo: 'Se fija el monto',
    texto:
      'El día hábil anterior al cumple, el monto queda fijo en pesos con el precio de ese día. Te avisamos cuánto es y a quién transferirle.',
    color: 'cielo',
  },
  {
    cuando: 'Después del cumple',
    titulo: 'Se paga y se festeja',
    texto:
      'Tenés una semana para transferir. Quien recauda marca los pagos y compra el regalo. La colecta siguiente la junta esta familia.',
    color: 'coral',
  },
  {
    cuando: 'A fin de año',
    titulo: 'La rueda dio la vuelta',
    texto: 'Cada familia recaudó una vez y aportó en todos los cumples, menos en el de su propio hijo.',
    color: 'mostaza',
  },
]

export interface Pregunta {
  pregunta: string
  respuesta: string
}

export const PREGUNTAS: Pregunta[] = [
  {
    pregunta: '¿Para quién es ColectaApp?',
    respuesta:
      'Para las familias de un mismo grado o curso de la escuela, de primer grado a fin de la secundaria. Por eso solo se pueden cargar chicos de 6 a 18 años: los que cumplen 6 este año (aunque en marzo todavía tengan 5) y hasta los 18.',
  },
  {
    pregunta: '¿La app maneja la plata?',
    respuesta:
      'No. Las transferencias se hacen desde tu banco o billetera al alias de quien recauda. La app solo lleva la cuenta de quién pagó.',
  },
  {
    pregunta: '¿Por qué no se pone un monto en pesos?',
    respuesta:
      'Porque con la inflación lo que alcanza en marzo no alcanza en noviembre. Medirlo en litros de nafta, dólares o cajitas felices hace que todos los chicos reciban un regalo del mismo valor.',
  },
  {
    pregunta: '¿Cuándo sé cuánto tengo que poner?',
    respuesta:
      'Antes del cumple ves un estimado con el precio de hoy. El día hábil anterior al cumple el monto queda fijo y ya no cambia.',
  },
  {
    pregunta: '¿Y si en un cumple no quiero o no puedo participar?',
    respuesta: 'En "Mis aportes" elegís "Esta vez no participo". No pasa nada: en el próximo cumple volvés a elegir.',
  },
  {
    pregunta: '¿Cómo sé que me toca recaudar?',
    respuesta:
      'Te aparece en "Mis aportes", en la sección "Colectas que recaudás". Es el cumple que viene justo después del de tu hijo.',
  },
  {
    pregunta: '¿Qué pasa si un precio no se actualiza?',
    respuesta:
      'El dólar y la nafta se actualizan solos desde fuentes públicas. Si una deja de responder, la organización carga el precio a mano en Índice. Es importante hacerlo antes de cada cumple: el monto se fija con el precio del día hábil anterior y, si ese día no hay precio, el monto de ese cumple no se puede fijar.',
  },
  {
    pregunta: '¿Me puede tocar recaudar dos veces?',
    respuesta:
      'No. La familia voluntaria recauda el primer cumple, así que su turno de siempre (el cumple que sigue al de su hijo) pasa a la familia del último cumple del año, que si no, no recaudaría nunca. Así cada familia recauda una vez.',
  },
  {
    pregunta: '¿Qué pasa si me sumo cuando el año ya empezó?',
    respuesta:
      'Podés aportar en los cumples que faltan. La rueda del año ya está armada, así que hablá con la organización para ver cómo incluir el cumple de tu hijo.',
  },
]
