package com.colectaapp.backend.colectas;

import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * Quién recauda cada colecta de la rueda.
 *
 * Regla base: cada colecta la recauda la familia del cumple anterior.
 * La primera colecta no tiene cumple anterior: la recauda el voluntario.
 *
 * Rotación justa: con la regla base, el voluntario recaudaría dos veces (la primera
 * colecta y su turno natural) y la familia del último cumple ninguna. Por eso el
 * turno natural del voluntario pasa a la familia del último cumple.
 */
@Service
public class AsignacionRecaudadorService {

    /**
     * Resultado de la asignación.
     *
     * @param recaudadores el recaudador de cada colecta, en el orden de la rueda
     * @param turnoCedido  posición de la colecta que el voluntario cedió a la familia
     *                     del último cumple, o -1 si no cedió ninguna
     */
    public record Asignacion(List<String> recaudadores, int turnoCedido) {
    }

    /**
     * @param padresEnOrden padre de cada colecta, en el orden de la rueda
     * @param voluntarioId  quien recauda la primera colecta
     */
    public Asignacion asignarRecaudadores(List<String> padresEnOrden, String voluntarioId) {
        List<String> recaudadores = new ArrayList<>();
        if (padresEnOrden.isEmpty()) {
            return new Asignacion(recaudadores, -1);
        }

        recaudadores.add(voluntarioId);
        for (int i = 1; i < padresEnOrden.size(); i++) {
            recaudadores.add(padresEnOrden.get(i - 1));
        }

        int turnoCedido = turnoQueCedeElVoluntario(padresEnOrden, recaudadores, voluntarioId);
        if (turnoCedido >= 0) {
            recaudadores.set(turnoCedido, padresEnOrden.get(padresEnOrden.size() - 1));
        }
        return new Asignacion(recaudadores, turnoCedido);
    }

    /**
     * Posición de la colecta que el voluntario cede a la familia del último cumple,
     * o -1 si no hace falta ceder ninguna.
     */
    private int turnoQueCedeElVoluntario(
            List<String> padresEnOrden, List<String> recaudadores, String voluntarioId) {

        if (padresEnOrden.size() < 2 || voluntarioId == null) {
            return -1;
        }
        String ultimaFamilia = padresEnOrden.get(padresEnOrden.size() - 1);

        // Si la última familia ya recauda alguna colecta (por ejemplo, porque tiene
        // otro hijo antes en la rueda) o es la misma voluntaria, no hay nada que ceder.
        if (ultimaFamilia.equals(voluntarioId) || recaudadores.contains(ultimaFamilia)) {
            return -1;
        }

        // El primer turno natural del voluntario: la colecta que sigue al cumple de su hijo.
        for (int i = 1; i < recaudadores.size(); i++) {
            if (voluntarioId.equals(recaudadores.get(i))) {
                return i;
            }
        }
        return -1;
    }
}
