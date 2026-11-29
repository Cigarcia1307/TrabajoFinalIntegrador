package com.colectaapp.backend.grupos;

import com.colectaapp.backend.colectas.CicloLectivo;
import com.colectaapp.backend.colectas.CicloLectivoService;
import com.colectaapp.backend.indices.dto.IndicesDtos.NuevaVotacionRequest;
import com.colectaapp.backend.indices.dto.IndicesDtos.VotacionGrupoResponse;
import com.colectaapp.backend.indices.votacion.VotacionGrupoService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
public class CreacionGrupoService {

    private final GrupoService grupoService;
    private final CicloLectivoService cicloLectivoService;
    private final VotacionGrupoService votacionGrupoService;

    public CreacionGrupoService(
            GrupoService grupoService,
            CicloLectivoService cicloLectivoService,
            VotacionGrupoService votacionGrupoService) {

        this.grupoService = grupoService;
        this.cicloLectivoService = cicloLectivoService;
        this.votacionGrupoService = votacionGrupoService;
    }

    @Transactional
    public CreacionGrupoResponse crearGrupoCompleto(
            String nombre,
            String participanteId,
            LocalDate fechaInicio,
            List<String> hijosIds,
            NuevaVotacionRequest opcionesVotacion) {

        // 1. Crear grupo y membresía del administrador.
        Grupo grupo = grupoService.crearGrupo(
                nombre, participanteId);

        // 2. Asociar los hijos seleccionados.
        MembresiaGrupo membresia =
                grupoService.asociarHijosAlGrupo(
                        grupo.getId(),
                        participanteId,
                        hijosIds);

        // 3. Crear el ciclo lectivo.
        CicloLectivo ciclo = cicloLectivoService.crearCiclo(
                grupo.getId(),
                participanteId,
                fechaInicio);

        // 4. Abrir automáticamente la votación.
        VotacionGrupoResponse votacion =
                votacionGrupoService.abrir(
                        grupo.getId(),
                        ciclo.getId(),
                        participanteId,
                        opcionesVotacion);

        // 5. Devolver el resultado completo.
        return new CreacionGrupoResponse(
                grupo,
                ciclo,
                membresia.getHijosIds(),
                votacion);
    }

    public record CreacionGrupoResponse(
            Grupo grupo,
            CicloLectivo ciclo,
            List<String> hijosIds,
            VotacionGrupoResponse votacion) {
    }
}