package com.colectaapp.backend.grupos;

import com.colectaapp.backend.indices.dto.IndicesDtos.NuevaVotacionRequest;
import com.colectaapp.backend.indices.dto.IndicesDtos.OpcionRequest;
import com.colectaapp.backend.participantes.Participante;
import com.colectaapp.backend.participantes.ParticipanteRepository;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/grupos")
public class GrupoController {

    private final GrupoService grupoService;
    private final CreacionGrupoService creacionGrupoService;
    private final ParticipanteRepository participanteRepository;

    public GrupoController(
            GrupoService grupoService,
            CreacionGrupoService creacionGrupoService,
            ParticipanteRepository participanteRepository) {

        this.grupoService = grupoService;
        this.creacionGrupoService = creacionGrupoService;
        this.participanteRepository = participanteRepository;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CreacionGrupoService.CreacionGrupoResponse crearGrupo(
            @Valid @RequestBody CrearGrupoRequest request,
            @AuthenticationPrincipal Jwt jwt) {

        Participante participante = obtenerParticipante(jwt);

        try {

            return creacionGrupoService.crearGrupoCompleto(
                    request.nombre(),
                    participante.getId(),
                    request.fechaInicio(),
                    request.hijosIds(),
                    new NuevaVotacionRequest(request.opciones()));

        } catch (IllegalArgumentException e) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    e.getMessage());
        }
    }

    @GetMapping("/mis-grupos")
    public List<Grupo> obtenerMisGrupos(
            @AuthenticationPrincipal Jwt jwt) {

        Participante participante = obtenerParticipante(jwt);

        return grupoService.obtenerMisGrupos(
                participante.getId());
    }

    @PutMapping("/{grupoId}/mis-hijos")
    public AsociarHijosResponse asociarHijos(
            @PathVariable String grupoId,
            @Valid @RequestBody AsociarHijosRequest request,
            @AuthenticationPrincipal Jwt jwt) {

        Participante participante = obtenerParticipante(jwt);

        try {

            MembresiaGrupo membresia =
                    grupoService.asociarHijosAlGrupo(
                            grupoId,
                            participante.getId(),
                            request.hijosIds());

            return new AsociarHijosResponse(
                    membresia.getGrupoId(),
                    membresia.getHijosIds());

        } catch (IllegalArgumentException e) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    e.getMessage());
        }
    }

    private Participante obtenerParticipante(Jwt jwt) {

        if (jwt == null) {

            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Debe iniciar sesión.");
        }

        return participanteRepository.findByEmail(jwt.getSubject())
                .filter(Participante::isActivo)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "El usuario no existe o está inactivo."));
    }

    public record CrearGrupoRequest(

            @NotBlank
            String nombre,

            @NotNull
            LocalDate fechaInicio,

            @NotEmpty
            List<@NotBlank String> hijosIds,

            @NotNull
            @Size(min = 3, max = 3)
            List<@NotNull @Valid OpcionRequest> opciones) {
    }

    public record AsociarHijosRequest(
            @NotEmpty
            List<@NotBlank String> hijosIds) {
    }

    public record AsociarHijosResponse(
            String grupoId,
            List<String> hijosIds) {
    }
}