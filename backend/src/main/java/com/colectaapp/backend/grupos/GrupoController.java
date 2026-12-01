package com.colectaapp.backend.grupos;

import com.colectaapp.backend.indices.dto.IndicesDtos.NuevaVotacionRequest;
import com.colectaapp.backend.indices.dto.IndicesDtos.OpcionRequest;
import com.colectaapp.backend.indices.votacion.VotacionGrupoService;
import com.colectaapp.backend.indices.votacion.VotacionGrupoService.ConsultaVotacionIngreso;
import com.colectaapp.backend.participantes.Participante;
import com.colectaapp.backend.participantes.ParticipanteRepository;
import com.colectaapp.backend.colectas.CicloLectivo;
import com.colectaapp.backend.colectas.CicloLectivoService;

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
    private final InvitacionGrupoService invitacionGrupoService;
    private final IngresoGrupoService ingresoGrupoService;
    private final GrupoRepository grupoRepository;
    private final VotacionGrupoService votacionGrupoService;
    private final CicloLectivoService cicloLectivoService;
    private final AdministracionGrupoService administracionGrupoService;

    public GrupoController(
            GrupoService grupoService,
            CreacionGrupoService creacionGrupoService,
            ParticipanteRepository participanteRepository,
            InvitacionGrupoService invitacionGrupoService,
            IngresoGrupoService ingresoGrupoService,
            GrupoRepository grupoRepository,
            VotacionGrupoService votacionGrupoService,
            CicloLectivoService cicloLectivoService,
            AdministracionGrupoService administracionGrupoService) {

        this.grupoService = grupoService;
        this.creacionGrupoService = creacionGrupoService;
        this.participanteRepository = participanteRepository;
        this.invitacionGrupoService = invitacionGrupoService;
        this.ingresoGrupoService = ingresoGrupoService;
        this.grupoRepository = grupoRepository;
        this.votacionGrupoService = votacionGrupoService;
        this.cicloLectivoService = cicloLectivoService;
        this.administracionGrupoService = administracionGrupoService;
    }

    // Crear un grupo completo.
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

    // Obtener los grupos del usuario autenticado.
    @GetMapping("/mis-grupos")
    public List<Grupo> obtenerMisGrupos(
            @AuthenticationPrincipal Jwt jwt) {

        Participante participante = obtenerParticipante(jwt);

        return grupoService.obtenerMisGrupos(
                participante.getId());
    }

    @GetMapping("/{grupoId}/ciclos")
    public List<CicloLectivo> listarCiclos(
            @PathVariable String grupoId,
            @AuthenticationPrincipal Jwt jwt) {
        Participante participante = obtenerParticipante(jwt);
        return cicloLectivoService.listarCiclos(
                grupoId, participante.getId());
    }

    @GetMapping("/{grupoId}/ciclos/activo")
    public CicloLectivo obtenerCicloActivo(
            @PathVariable String grupoId,
            @AuthenticationPrincipal Jwt jwt) {
        Participante participante = obtenerParticipante(jwt);
        return cicloLectivoService.obtenerCicloActivo(
                grupoId, participante.getId());
    }

    // Consultar el grupo y sus condiciones mediante invitación.
    @PostMapping("/invitaciones/consultar")
    public ConsultaInvitacionResponse consultarInvitacion(
            @Valid @RequestBody ConsultarInvitacionRequest request,
            @AuthenticationPrincipal Jwt jwt) {

        obtenerParticipante(jwt);

        InvitacionGrupo invitacion =
                invitacionGrupoService.validarCodigo(
                        request.codigo());

        Grupo grupo = grupoRepository
                .findById(invitacion.getGrupoId())
                .filter(Grupo::isActivo)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "El grupo no existe o está inactivo."));

        ConsultaVotacionIngreso votacion =
                votacionGrupoService.consultarParaIngreso(
                        grupo.getId());

        return new ConsultaInvitacionResponse(
                grupo.getId(),
                grupo.getNombre(),
                votacion);
    }

    // Ingresar a un grupo mediante invitación.
    @PostMapping("/ingresar")
    @ResponseStatus(HttpStatus.CREATED)
    public IngresoGrupoService.IngresoGrupoResponse ingresarGrupo(
            @Valid @RequestBody IngresarGrupoRequest request,
            @AuthenticationPrincipal Jwt jwt) {

        Participante participante = obtenerParticipante(jwt);

        try {

            return ingresoGrupoService.ingresarAlGrupo(
                    request.codigo(),
                    participante.getId(),
                    request.hijosIds(),
                    request.aceptaCondiciones(),
                    request.indiceVotado(),
                    request.votacionId(),
                    request.indiceAceptado(),
                    request.cantidadAceptada());

        } catch (IllegalArgumentException e) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    e.getMessage());
        }
    }

    // Regenerar el código de invitación.
    @PostMapping("/{grupoId}/invitaciones/regenerar")
    @ResponseStatus(HttpStatus.CREATED)
    public InvitacionGrupoService.InvitacionGrupoResponse
    regenerarInvitacion(
            @PathVariable String grupoId,
            @AuthenticationPrincipal Jwt jwt) {

        Participante participante = obtenerParticipante(jwt);

        return invitacionGrupoService.regenerarInvitacion(
                grupoId,
                participante.getId());
    }

    // Asociar los hijos seleccionados al grupo.
    @PutMapping("/{grupoId}/mis-hijos")
    public AdministracionGrupoService.SolicitudRespuesta asociarHijos(
            @PathVariable String grupoId,
            @Valid @RequestBody AsociarHijosRequest request,
            @AuthenticationPrincipal Jwt jwt) {

        Participante participante = obtenerParticipante(jwt);

        try {

            return administracionGrupoService.cambiarHijos(
                    grupoId, participante.getId(), request.hijosIds());

        } catch (IllegalArgumentException e) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    e.getMessage());
        }
    }

    // Obtener el participante autenticado.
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

    // DTO para crear un grupo.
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

    // DTO para consultar una invitación.
    public record ConsultarInvitacionRequest(

            @NotBlank
            String codigo) {
    }

    public record ConsultaInvitacionResponse(
            String grupoId,
            String nombre,
            ConsultaVotacionIngreso votacion) {
    }

    // DTO para ingresar a un grupo.
    public record IngresarGrupoRequest(

            @NotBlank
            String codigo,

            @NotEmpty
            List<@NotBlank String> hijosIds,

            @NotBlank
            String votacionId,

            boolean aceptaCondiciones,

            String indiceVotado,

            String indiceAceptado,

            Double cantidadAceptada) {
    }

    // DTO para asociar hijos.
    public record AsociarHijosRequest(

            @NotEmpty
            List<@NotBlank String> hijosIds) {
    }

}