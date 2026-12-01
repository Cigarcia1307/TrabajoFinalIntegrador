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

import java.util.List;

@RestController
@RequestMapping("/api/grupos/{grupoId}/ciclos/{cicloLectivoId}/colectas")
public class ColectaGrupoController {

    private final ColectaRepository colectaRepository;
    private final MembresiaGrupoRepository membresiaRepository;
    private final ParticipanteRepository participanteRepository;
    private final ColectaGrupoService colectaGrupoService;

    public ColectaGrupoController(
            ColectaRepository colectaRepository,
            MembresiaGrupoRepository membresiaRepository,
            ParticipanteRepository participanteRepository,
            ColectaGrupoService colectaGrupoService) {
        this.colectaRepository = colectaRepository;
        this.membresiaRepository = membresiaRepository;
        this.participanteRepository = participanteRepository;
        this.colectaGrupoService = colectaGrupoService;
    }

    @GetMapping("/{colectaId}/recaudador")
    public RecaudadorGrupoResponse obtenerRecaudador(
            @PathVariable String grupoId,
            @PathVariable String cicloLectivoId,
            @PathVariable String colectaId,
            @AuthenticationPrincipal Jwt jwt) {
        String participanteId = autenticarMiembro(grupoId, jwt.getSubject());
        Colecta colecta = colectaRepository.findById(colectaId)
                .filter(c -> grupoId.equals(c.getGrupoId()))
                .filter(c -> cicloLectivoId.equals(c.getCicloLectivoId()))
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Colecta no encontrada"));
        validarAccesoColecta(colecta, participanteId);
        Participante recaudador = participanteRepository.findById(colecta.getRecaudadorId())
                .filter(Participante::isActivo)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Recaudador no encontrado"));
        return new RecaudadorGrupoResponse(
                recaudador.getId(),
                recaudador.getNombre(),
                recaudador.getApellido(),
                recaudador.getCbuAlias());
    }

    @GetMapping
    public List<Colecta> listar(
            @PathVariable String grupoId,
            @PathVariable String cicloLectivoId,
            @AuthenticationPrincipal Jwt jwt) {
        String participanteId = autenticarMiembro(grupoId, jwt.getSubject());
        colectaGrupoService.generarOSincronizar(grupoId, cicloLectivoId);
        var colectas = colectaRepository.findByGrupoIdAndCicloLectivoId(
                grupoId, cicloLectivoId);
        boolean miembroActivo = esMembresiaActiva(grupoId, participanteId);
        return colectas.stream()
                .filter(Colecta::isActivo)
                .filter(c -> miembroActivo || tieneDeudaPendiente(c, participanteId))
                .sorted(java.util.Comparator.comparingInt(Colecta::getOrdenEnLaRueda))
                .toList();
    }

    @GetMapping("/{colectaId}")
    public Colecta obtener(
            @PathVariable String grupoId,
            @PathVariable String cicloLectivoId,
            @PathVariable String colectaId,
            @AuthenticationPrincipal Jwt jwt) {
        String participanteId = autenticarMiembro(grupoId, jwt.getSubject());
        Colecta colecta = colectaRepository.findById(colectaId)
                .filter(c -> grupoId.equals(c.getGrupoId()))
                .filter(c -> cicloLectivoId.equals(c.getCicloLectivoId()))
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Colecta no encontrada"));
        validarAccesoColecta(colecta, participanteId);
        return colecta;
    }

    private String autenticarMiembro(String grupoId, String email) {
        var participante = participanteRepository.findByEmail(email)
                .filter(p -> p.isActivo())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED, "Usuario no encontrado"));
        membresiaRepository
                .findByGrupoIdAndParticipanteId(grupoId, participante.getId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.FORBIDDEN, "No pertenece al grupo"));
        return participante.getId();
    }

    private boolean esMembresiaActiva(String grupoId, String participanteId) {
        return membresiaRepository.findByGrupoIdAndParticipanteId(grupoId, participanteId)
                .filter(m -> m.isActivo())
                .isPresent();
    }

    private void validarAccesoColecta(Colecta colecta, String participanteId) {
        if (!esMembresiaActiva(colecta.getGrupoId(), participanteId)
                && !tieneDeudaPendiente(colecta, participanteId)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Solo los miembros activos o quienes tengan un aporte pendiente pueden consultar esta colecta");
        }
    }

    private boolean tieneDeudaPendiente(Colecta colecta, String participanteId) {
        return colecta.getAportes() != null
                && colecta.getAportes().stream().anyMatch(a ->
                        participanteId.equals(a.getPadreId())
                                && Boolean.TRUE.equals(a.getParticipa())
                                && !a.isPagado());
    }

    public record RecaudadorGrupoResponse(
            String id,
            String nombre,
            String apellido,
            String cbuAlias) {
    }
}
