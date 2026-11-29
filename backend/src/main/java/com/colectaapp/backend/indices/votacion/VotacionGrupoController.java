package com.colectaapp.backend.indices.votacion;

import com.colectaapp.backend.colectas.CicloLectivoRepository;
import com.colectaapp.backend.grupos.MembresiaGrupoRepository;
import com.colectaapp.backend.indices.dto.IndicesDtos.VotacionGrupoResponse;
import com.colectaapp.backend.indices.dto.IndicesDtos.VotoRequest;
import com.colectaapp.backend.participantes.ParticipanteRepository;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/grupos/{grupoId}/votacion")
public class VotacionGrupoController {

    private final VotacionGrupoService service;
    private final CicloLectivoRepository cicloRepository;
    private final ParticipanteRepository participanteRepository;
    private final MembresiaGrupoRepository membresiaRepository;

    public VotacionGrupoController(
            VotacionGrupoService service,
            CicloLectivoRepository cicloRepository,
            ParticipanteRepository participanteRepository,
            MembresiaGrupoRepository membresiaRepository) {

        this.service = service;
        this.cicloRepository = cicloRepository;
        this.participanteRepository = participanteRepository;
        this.membresiaRepository = membresiaRepository;
    }

    @GetMapping
    public VotacionGrupoResponse consultar(
            @PathVariable String grupoId,
            @AuthenticationPrincipal Jwt jwt) {

        String participanteId = obtenerParticipanteId(jwt);

        return service.consultar(
                grupoId,
                obtenerCicloId(grupoId, participanteId),
                participanteId);
    }

    @PostMapping("/votar")
    public VotacionGrupoResponse votar(
            @PathVariable String grupoId,
            @Valid @RequestBody VotoRequest request,
            @AuthenticationPrincipal Jwt jwt) {

        String participanteId = obtenerParticipanteId(jwt);

        return service.votar(
                grupoId,
                obtenerCicloId(grupoId, participanteId),
                participanteId,
                request.indice());
    }

    @PostMapping("/desempatar")
    public VotacionGrupoResponse desempatar(
            @PathVariable String grupoId,
            @Valid @RequestBody VotoRequest request,
            @AuthenticationPrincipal Jwt jwt) {

        String participanteId = obtenerParticipanteId(jwt);

        return service.desempatar(
                grupoId,
                obtenerCicloId(grupoId, participanteId),
                participanteId,
                request.indice());
    }

    private String obtenerCicloId(
            String grupoId, String participanteId) {

        membresiaRepository
                .findByGrupoIdAndParticipanteId(grupoId, participanteId)
                .filter(membresia -> membresia.isActivo())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "No pertenecés a este grupo."));

        return cicloRepository
                .findByGrupoIdAndActivoTrue(grupoId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "No existe un ciclo lectivo activo."))
                .getId();
    }

    private String obtenerParticipanteId(Jwt jwt) {

        if (jwt == null) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Debe iniciar sesión.");
        }

        return participanteRepository
                .findByEmail(jwt.getSubject())
                .filter(p -> p.isActivo())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "La cuenta no está activa."))
                .getId();
    }
}