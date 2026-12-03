import { CheckCircle2, CircleX } from "lucide-react";
import { Boton } from "../../../components/ui";
import type { Beneficiario } from "../../../types/api";
import { fechaLegible } from "../lib/pedidosFecha";

/**
 * Le cuenta a la familia cómo terminó su pedido de cambio de fecha de cumple:
 * en verde si se aprobó, en rojo suave si no. Queda hasta que toca "Entendido".
 */
export function AvisoResultadoFecha({
  hijo,
  guardando,
  onEntendido,
}: {
  hijo: Beneficiario;
  guardando: boolean;
  onEntendido: () => void;
}) {
  if (!hijo.resultadoUltimaSolicitud) return null;
  const aprobada = hijo.resultadoUltimaSolicitud === "APROBADA";
  const fecha = hijo.fechaUltimaSolicitud
    ? fechaLegible(hijo.fechaUltimaSolicitud)
    : "";

  return (
    // @container: se acomoda al ancho de donde esté (Inicio o la tarjeta angosta de Mis hijos).
    <div className="@container">
      <div
        role="status"
        className={`flex flex-col items-start gap-3 rounded-control border p-4 @lg:flex-row @lg:items-center @lg:justify-between ${
          aprobada
            ? "border-pagado/30 bg-pagado-bg text-pagado"
            : "border-error/30 bg-error-bg text-error"
        }`}
      >
        <p className="flex items-start gap-3">
          {aprobada ? (
            <CheckCircle2 size={22} className="shrink-0" aria-hidden />
          ) : (
            <CircleX size={22} className="shrink-0" aria-hidden />
          )}
          <span>
            {aprobada ? (
              <>
                <span className="font-bold">
                  La organización aprobó el cambio:
                </span>{" "}
                el cumple de {hijo.nombre} ahora es el {fecha}.
              </>
            ) : (
              <>
                <span className="font-bold">
                  La organización no aprobó el cambio de fecha de {hijo.nombre}
                </span>
                {fecha && ` (pediste el ${fecha})`}. Sigue con la fecha
                anterior. Si creés que es un error, hablalo con la organización.
              </>
            )}
          </span>
        </p>
        <Boton
          variante="secundario"
          disabled={guardando}
          onClick={onEntendido}
          className="shrink-0"
        >
          Entendido
        </Boton>
      </div>
    </div>
  );
}
