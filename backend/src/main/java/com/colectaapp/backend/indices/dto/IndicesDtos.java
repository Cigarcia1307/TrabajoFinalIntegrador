package com.colectaapp.backend.indices.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public final class IndicesDtos {

    private IndicesDtos() {
    }

    public record IndiceResponse(
            String id,
            String nombre,
            String unidad,
            String unidadPlural) {
    }

    public record IndiceVigenteResponse(
            String votacionId,
            String indice,
            double cantidadUnidades,
            LocalDate vigenteDesde) {
    }

    public record ResultadoOpcion(
            String indice,
            double cantidadUnidades,
            int votos) {
    }

    public record VotacionAbiertaResponse(
            String id,
            int cicloLectivo,
            LocalDate fechaApertura,
            String creadaPor,
            List<ResultadoOpcion> opciones,
            String miVoto,
            int cantidadVotaron,
            int cantidadParticipantes) {
    }

    // Nueva respuesta para votaciones por grupo.
    public record VotacionGrupoResponse(
            String id,
            String grupoId,
            String cicloLectivoId,
            String estado,
            LocalDate fechaApertura,
            Instant fechaVencimiento,
            LocalDate fechaCierre,
            List<ResultadoOpcion> opciones,
            String miVoto,
            int cantidadVotaron,
            int cantidadParticipantes,
            String indiceElegido,
            Double cantidadUnidades,
            boolean puedeVotar,
            boolean puedeDesempatar) {
    }

    public record VotoRequest(
            @NotBlank String indice) {
    }

    public record OpcionRequest(
            @NotBlank String indice,
            @NotNull @Positive Double cantidadUnidades) {
    }

    public record NuevaVotacionRequest(
            @NotNull @Size(min = 2)
            List<@Valid OpcionRequest> opciones) {
    }

    public record CierreRequest(
            String desempate) {
    }

    public record CargaCotizacionRequest(
            @NotNull @Positive Double valorUnitarioArs,
            LocalDate fecha) {
    }
}