package com.colectaapp.backend.grupos;

import com.colectaapp.backend.participantes.Participante;
import com.colectaapp.backend.participantes.ParticipanteRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/grupos/{grupoId}")
public class AdministracionGrupoController {

    private final AdministracionGrupoService administracionService;
    private final ParticipanteRepository participanteRepository;

    public AdministracionGrupoController(
            AdministracionGrupoService administracionService,
            ParticipanteRepository participanteRepository) {
        this.administracionService = administracionService;
        this.participanteRepository = participanteRepository;
    }

    @GetMapping("/mi-membresia")
    public AdministracionGrupoService.MembresiaRespuesta miMembresia(
            @PathVariable String grupoId, @AuthenticationPrincipal Jwt jwt) {
        return administracionService.obtenerMiMembresia(
                grupoId, participanteAutenticado(jwt).getId());
    }

    @GetMapping("/solicitudes")
    public List<AdministracionGrupoService.SolicitudRespuesta> solicitudes(
            @PathVariable String grupoId, @AuthenticationPrincipal Jwt jwt) {
        return administracionService.listarSolicitudes(
                grupoId, participanteAutenticado(jwt).getId());
    }

    @PostMapping("/solicitudes/{solicitudId}/resolver")
    public AdministracionGrupoService.SolicitudRespuesta resolver(
            @PathVariable String grupoId,
            @PathVariable String solicitudId,
            @Valid @RequestBody ResolverSolicitudRequest request,
            @AuthenticationPrincipal Jwt jwt) {
        return administracionService.resolver(
                grupoId, participanteAutenticado(jwt).getId(),
                solicitudId, request.aprobar());
    }

    @PostMapping("/mi-membresia/salir")
    public AdministracionGrupoService.SolicitudRespuesta salir(
            @PathVariable String grupoId, @AuthenticationPrincipal Jwt jwt) {
        return administracionService.solicitarBaja(
                grupoId, participanteAutenticado(jwt).getId());
    }

    @PostMapping("/administrador/transferir")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void transferirAdministracion(
            @PathVariable String grupoId,
            @Valid @RequestBody TransferirAdministracionRequest request,
            @AuthenticationPrincipal Jwt jwt) {
        administracionService.transferirAdministracion(
                grupoId, participanteAutenticado(jwt).getId(),
                request.nuevoAdministradorId());
    }

    private Participante participanteAutenticado(Jwt jwt) {
        if (jwt == null) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED, "Debe iniciar sesión.");
        }
        return participanteRepository.findByEmail(jwt.getSubject())
                .filter(Participante::isActivo)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED, "Usuario no encontrado."));
    }

    public record ResolverSolicitudRequest(boolean aprobar) {
    }

    public record TransferirAdministracionRequest(@NotBlank String nuevoAdministradorId) {
    }
}
