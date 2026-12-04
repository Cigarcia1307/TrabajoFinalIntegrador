package com.colectaapp.backend.colectas;

import java.time.LocalDate;
import java.util.List;

/** Respuestas de la pantalla "Rueda del año" (solo la organizadora). */
public final class RuedaDtos {

    private RuedaDtos() {
    }

    /**
     * GET /api/ciclos/{anio}/rueda
     *
     * @param generada           true si la rueda ya está armada (entonces `colectas` es la real)
     * @param voluntarioId       quien recauda la primera colecta en esta vista
     * @param voluntarios        familias que se postularon como voluntarias, en orden
     * @param familias           todas las familias activas, para elegir otra voluntaria
     * @param familiasSinHijos   familias que todavía no cargaron hijos: no van a tener colecta
     * @param sePuedeCambiarVoluntario true si la rueda está armada pero ninguna colecta empezó a
     *                           cobrarse: la organizadora todavía puede cambiar el voluntario
     */
    public record RuedaResponse(
            int anio,
            boolean generada,
            String voluntarioId,
            List<Voluntario> voluntarios,
            List<Familia> familias,
            List<String> familiasSinHijos,
            List<ColectaDeLaRueda> colectas,
            boolean sePuedeCambiarVoluntario) {
    }

    public record Voluntario(String participanteId, String nombre, String rol) {
    }

    public record Familia(String participanteId, String nombre) {
    }

    /**
     * Una colecta de la rueda, armada o en vista previa.
     *
     * @param turnoCedido true si esta colecta le tocaba al voluntario y pasó a la
     *                    familia del último cumple (rotación justa)
     */
    public record ColectaDeLaRueda(
            int orden,
            String beneficiarioNombre,
            LocalDate fechaCumpleanos,
            String padreId,
            String padreNombre,
            String recaudadorId,
            String recaudadorNombre,
            boolean esPrimeraVoluntaria,
            boolean turnoCedido) {
    }
}
