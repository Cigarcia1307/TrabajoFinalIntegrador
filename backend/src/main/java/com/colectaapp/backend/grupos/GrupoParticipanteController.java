package com.colectaapp.backend.grupos;

import com.colectaapp.backend.participantes.Participante;
import com.colectaapp.backend.participantes.ParticipanteRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/grupos/{grupoId}/participantes")
public class GrupoParticipanteController {

    private final MembresiaGrupoRepository membresiaRepository;
    private final ParticipanteRepository participanteRepository;

    public GrupoParticipanteController(
            MembresiaGrupoRepository membresiaRepository,
            ParticipanteRepository participanteRepository) {
        this.membresiaRepository = membresiaRepository;
        this.participanteRepository = participanteRepository;
    }

    @GetMapping
    public List<ParticipanteGrupoResponse> listar(
            @PathVariable String grupoId,
            @AuthenticationPrincipal Jwt jwt) {
        Participante solicitante = participanteRepository.findByEmail(jwt.getSubject())
                .filter(Participante::isActivo)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED, "Usuario no encontrado"));
        membresiaRepository.findByGrupoIdAndParticipanteId(
                        grupoId, solicitante.getId())
                .filter(MembresiaGrupo::isActivo)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.FORBIDDEN, "No pertenece al grupo"));

        return membresiaRepository.findByGrupoIdAndActivoTrue(grupoId).stream()
                .map(MembresiaGrupo::getParticipanteId)
                .map(participanteRepository::findById)
                .flatMap(java.util.Optional::stream)
                .filter(Participante::isActivo)
                .map(p -> new ParticipanteGrupoResponse(
                        p.getId(), p.getNombre(), p.getApellido()))
                .toList();
    }

    public record ParticipanteGrupoResponse(
            String id,
            String nombre,
            String apellido) {
    }
}
