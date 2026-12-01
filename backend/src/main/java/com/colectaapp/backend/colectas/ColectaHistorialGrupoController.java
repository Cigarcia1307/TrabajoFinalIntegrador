package com.colectaapp.backend.colectas;

import com.colectaapp.backend.grupos.MembresiaGrupoRepository;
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

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Comparator;
import java.util.List;

@RestController
@RequestMapping("/api/grupos/{grupoId}/colectas/historial")
public class ColectaHistorialGrupoController {

    private static final ZoneId ZONA_HORARIA =
            ZoneId.of("America/Argentina/Buenos_Aires");

    private final ColectaRepository colectaRepository;
    private final MembresiaGrupoRepository membresiaRepository;
    private final ParticipanteRepository participanteRepository;

    public ColectaHistorialGrupoController(
            ColectaRepository colectaRepository,
            MembresiaGrupoRepository membresiaRepository,
            ParticipanteRepository participanteRepository) {
        this.colectaRepository = colectaRepository;
        this.membresiaRepository = membresiaRepository;
        this.participanteRepository = participanteRepository;
    }

    @GetMapping
    public List<Colecta> listar(
            @PathVariable String grupoId,
            @AuthenticationPrincipal Jwt jwt) {
        Participante participante = participanteRepository.findByEmail(jwt.getSubject())
                .filter(Participante::isActivo)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED, "Usuario no encontrado."));
        membresiaRepository.findByGrupoIdAndParticipanteId(
                        grupoId, participante.getId())
                .filter(m -> m.isActivo())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.FORBIDDEN, "No pertenece al grupo."));

        LocalDate hoy = LocalDate.now(ZONA_HORARIA);
        return colectaRepository.findByGrupoId(grupoId).stream()
                .filter(c -> !c.isActivo()
                        || "cerrada".equals(c.getEstadoColecta())
                        || (c.getFechaCumpleanos() != null
                        && c.getFechaCumpleanos().isBefore(hoy)))
                .sorted(Comparator.comparing(
                        Colecta::getFechaCumpleanos,
                        Comparator.nullsLast(Comparator.naturalOrder())))
                .toList();
    }
}
