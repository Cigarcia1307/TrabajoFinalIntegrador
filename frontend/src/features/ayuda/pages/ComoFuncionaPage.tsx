import { Boton, EncabezadoPagina } from '../../../components/ui'
import { ANIO, IDEA, IDEA_EN_UNA_FRASE, PARA_QUIEN, PREGUNTAS, ROLES } from '../contenido'
import { DibujoRueda } from '../components/DibujoRueda'
import { Chip, TarjetaRol } from '../components/piezas'
import { FONDO, ICONO_IDEA } from '../estilos'
import { mostrarBienvenida } from '../bienvenida'

/**
 * Manual simple de ColectaApp: la idea, la rueda, quién hace qué, el año y
 * preguntas frecuentes. Siempre accesible desde Inicio y Perfil.
 */
export function ComoFuncionaPage() {
  return (
    <section className="flex flex-col gap-10">
      <EncabezadoPagina
        color="cielo"
        etiqueta="Ayuda"
        titulo="¿Cómo funciona ColectaApp?"
        descripcion={`${PARA_QUIEN} ${IDEA_EN_UNA_FRASE}`}
      />

      {/* La idea */}
      <section aria-labelledby="titulo-idea" className="flex flex-col gap-4">
        <h2 id="titulo-idea" className="text-h2 font-extrabold">La idea en 30 segundos</h2>
        <div className="grid gap-4 md:grid-cols-3">
          {IDEA.map((punto, i) => (
            <article key={punto.titulo} className="flex flex-col gap-3 rounded-card bg-superficie p-5 shadow-sutil">
              <Chip icono={ICONO_IDEA[i]} color={punto.color} />
              <h3 className="text-lead font-extrabold">{punto.titulo}</h3>
              <p className="text-body text-texto-suave">{punto.texto}</p>
            </article>
          ))}
        </div>
      </section>

      {/* La rueda */}
      <section
        aria-labelledby="titulo-rueda"
        className="grid items-center gap-6 rounded-card bg-superficie p-6 shadow-sutil md:grid-cols-[1fr_1.1fr]"
      >
        <DibujoRueda className="mx-auto w-full max-w-xs" />
        <div className="flex flex-col gap-3">
          <h2 id="titulo-rueda" className="text-h2 font-extrabold">La rueda</h2>
          <p className="text-body">
            Los cumples del grado se ordenan por fecha. La familia de cada cumple recauda la colecta del cumple
            siguiente, y así la rueda gira todo el año.
          </p>
          <p className="text-body text-texto-suave">
            Por ejemplo: después de que se junta la plata para Tomás en marzo, la familia de Tomás recauda para Sofía en
            junio. El primer cumple del año lo recauda una familia voluntaria.
          </p>
        </div>
      </section>

      {/* Roles */}
      <section aria-labelledby="titulo-roles" className="flex flex-col gap-4">
        <div>
          <h2 id="titulo-roles" className="text-h2 font-extrabold">Quién hace qué</h2>
          <p className="text-body text-texto-suave">
            Todas las personas son una familia. Además, en algún momento del año te puede tocar alguno de estos papeles.
          </p>
        </div>
        <div className="grid gap-4 md:grid-cols-2">
          {ROLES.map((rol) => (
            <TarjetaRol key={rol.id} rol={rol} />
          ))}
        </div>
      </section>

      {/* El año */}
      <section aria-labelledby="titulo-anio" className="flex flex-col gap-4">
        <h2 id="titulo-anio" className="text-h2 font-extrabold">Tu año en 4 momentos</h2>
        <ol className="flex flex-col gap-4">
          {ANIO.map((momento, i) => (
            <li key={momento.titulo} className="flex gap-4">
              <div className="flex flex-col items-center">
                <span
                  className={`flex size-10 shrink-0 items-center justify-center rounded-full font-extrabold text-tinta ${FONDO[momento.color]}`}
                >
                  {i + 1}
                </span>
                {i < ANIO.length - 1 && <span aria-hidden className="mt-2 w-0.5 flex-1 bg-borde" />}
              </div>
              <div className="flex-1 rounded-card bg-superficie p-5 shadow-sutil">
                <p className="text-caption font-bold tracking-wider text-texto-suave uppercase">{momento.cuando}</p>
                <h3 className="text-lead font-extrabold">{momento.titulo}</h3>
                <p className="text-body text-texto-suave">{momento.texto}</p>
              </div>
            </li>
          ))}
        </ol>
      </section>

      {/* Preguntas */}
      <section aria-labelledby="titulo-preguntas" className="flex flex-col gap-4">
        <h2 id="titulo-preguntas" className="text-h2 font-extrabold">Preguntas frecuentes</h2>
        <div className="flex flex-col divide-y divide-borde rounded-card bg-superficie px-5 shadow-sutil">
          {PREGUNTAS.map((p) => (
            <details key={p.pregunta} className="group py-4">
              <summary className="flex min-h-11 cursor-pointer list-none items-center justify-between gap-3 font-bold [&::-webkit-details-marker]:hidden">
                {p.pregunta}
                <span aria-hidden className="text-h3 leading-none transition-transform group-open:rotate-45">
                  +
                </span>
              </summary>
              <p className="pt-2 text-body text-texto-suave">{p.respuesta}</p>
            </details>
          ))}
        </div>
      </section>

      <div className="flex justify-center">
        <Boton variante="secundario" onClick={mostrarBienvenida}>
          Ver la bienvenida de nuevo
        </Boton>
      </div>
    </section>
  )
}
