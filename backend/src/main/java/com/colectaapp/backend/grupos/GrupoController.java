package com.colectaapp.backend.grupos;

import com.colectaapp.backend.participantes.Participante;
import com.colectaapp.backend.participantes.ParticipanteRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/grupos")
public class GrupoController {

    private final GrupoService grupoService;
    private final ParticipanteRepository participanteRepository;

    public GrupoController(
            GrupoService grupoService,
            ParticipanteRepository participanteRepository) {

        this.grupoService = grupoService;
        this.participanteRepository = participanteRepository;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Grupo crearGrupo(
            @RequestBody CrearGrupoRequest request,
            @AuthenticationPrincipal Jwt jwt) {

        Participante participante = obtenerParticipante(jwt);

        if (request.nombre() == null || request.nombre().isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El nombre del grupo es obligatorio.");
        }

        return grupoService.crearGrupo(
                request.nombre(),
                participante.getId());
    }

    @GetMapping("/mis-grupos")
    public List<Grupo> obtenerMisGrupos(
            @AuthenticationPrincipal Jwt jwt) {

        Participante participante = obtenerParticipante(jwt);

        return grupoService.obtenerMisGrupos(
                participante.getId());
    }

    private Participante obtenerParticipante(Jwt jwt) {

        return participanteRepository.findByEmail(jwt.getSubject())
                .filter(Participante::isActivo)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "El usuario no existe o está inactivo."));
    }

    public record CrearGrupoRequest(String nombre) {
    }
}