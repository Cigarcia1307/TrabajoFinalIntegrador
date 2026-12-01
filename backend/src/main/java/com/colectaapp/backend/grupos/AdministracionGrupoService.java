package com.colectaapp.backend.grupos;

import com.colectaapp.backend.auth.Rol;
import com.colectaapp.backend.colectas.CicloLectivo;
import com.colectaapp.backend.colectas.CicloLectivoRepository;
import com.colectaapp.backend.colectas.Colecta;
import com.colectaapp.backend.colectas.ColectaGrupoService;
import com.colectaapp.backend.colectas.ColectaRepository;
import com.colectaapp.backend.participantes.Beneficiario;
import com.colectaapp.backend.participantes.Participante;
import com.colectaapp.backend.participantes.ParticipanteRepository;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class AdministracionGrupoService {

    private final GrupoService grupoService;
    private final MembresiaGrupoRepository membresiaRepository;
    private final ParticipanteRepository participanteRepository;
    private final CicloLectivoRepository cicloRepository;
    private final ColectaRepository colectaRepository;
    private final ColectaGrupoService colectaGrupoService;
    private final SolicitudGrupoRepository solicitudRepository;

    public AdministracionGrupoService(
            GrupoService grupoService,
            MembresiaGrupoRepository membresiaRepository,
            ParticipanteRepository participanteRepository,
            CicloLectivoRepository cicloRepository,
            ColectaRepository colectaRepository,
            ColectaGrupoService colectaGrupoService,
            SolicitudGrupoRepository solicitudRepository) {
        this.grupoService = grupoService;
        this.membresiaRepository = membresiaRepository;
        this.participanteRepository = participanteRepository;
        this.cicloRepository = cicloRepository;
        this.colectaRepository = colectaRepository;
        this.colectaGrupoService = colectaGrupoService;
        this.solicitudRepository = solicitudRepository;
    }

    @Transactional
    public SolicitudRespuesta cambiarHijos(
            String grupoId, String participanteId, List<String> hijosIds) {
        MembresiaGrupo membresia = membresiaActiva(grupoId, participanteId);
        Participante participante = participanteActivo(participanteId);
        validarHijos(participante, hijosIds);
        List<String> hijosActuales = membresia.getHijosIds() == null
                ? List.of()
                : membresia.getHijosIds();
        if (hijosActuales.equals(hijosIds)) {
            return new SolicitudRespuesta(grupoId, null,
                    SolicitudGrupo.CAMBIO_HIJOS, hijosIds, "APLICADO",
                    "No hubo cambios en los hijos asociados.", List.of());
        }

        CicloLectivo ciclo = cicloActivo(grupoId);
        if (tieneDeudaPendiente(grupoId, participanteId)) {
            return crearSolicitud(grupoId, participanteId,
                    SolicitudGrupo.CAMBIO_HIJOS, hijosIds);
        }

        grupoService.asociarHijosAlGrupo(grupoId, participanteId, hijosIds);
        sincronizar(grupoId, ciclo);
        return new SolicitudRespuesta(grupoId, null,
                SolicitudGrupo.CAMBIO_HIJOS, hijosIds, "APLICADO",
                "Los hijos asociados al grupo se actualizaron.", List.of());
    }

    @Transactional
    public SolicitudRespuesta solicitarBaja(String grupoId, String participanteId) {
        MembresiaGrupo membresia = membresiaActiva(grupoId, participanteId);
        if (membresia.getRol() == Rol.ADMINISTRADOR) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Transferí la administración antes de salir del grupo.");
        }
        CicloLectivo ciclo = cicloActivo(grupoId);
        if (tieneDeudaPendiente(grupoId, participanteId)) {
            return crearSolicitud(grupoId, participanteId, SolicitudGrupo.BAJA, List.of());
        }
        membresia.setActivo(false);
        membresiaRepository.save(membresia);
        sincronizar(grupoId, ciclo);
        return new SolicitudRespuesta(grupoId, null,
                SolicitudGrupo.BAJA, List.of(), "APLICADO",
                "Ya no pertenecés al grupo.", List.of());
    }

    public List<SolicitudRespuesta> listarSolicitudes(
            String grupoId, String participanteId) {
        MembresiaGrupo membresia = membresiaActiva(grupoId, participanteId);
        List<SolicitudGrupo> solicitudes = membresia.getRol() == Rol.ADMINISTRADOR
                ? solicitudRepository.findByGrupoIdAndEstadoOrderByFechaSolicitudAsc(
                        grupoId, SolicitudGrupo.PENDIENTE)
                : solicitudRepository.findByGrupoIdAndParticipanteIdOrderByFechaSolicitudDesc(
                        grupoId, participanteId);
        return solicitudes.stream().map(this::respuesta).toList();
    }

    @Transactional
    public SolicitudRespuesta resolver(
            String grupoId, String administradorId, String solicitudId, boolean aprobar) {
        exigirAdministrador(grupoId, administradorId);
        SolicitudGrupo solicitud = solicitudRepository.findById(solicitudId)
                .filter(s -> grupoId.equals(s.getGrupoId()))
                .filter(s -> SolicitudGrupo.PENDIENTE.equals(s.getEstado()))
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "La solicitud pendiente no existe."));
        MembresiaGrupo solicitante = membresiaActiva(grupoId, solicitud.getParticipanteId());

        if (aprobar) {
            if (SolicitudGrupo.CAMBIO_HIJOS.equals(solicitud.getTipo())) {
                grupoService.asociarHijosAlGrupo(
                        grupoId, solicitud.getParticipanteId(), solicitud.getHijosIds());
            } else if (SolicitudGrupo.BAJA.equals(solicitud.getTipo())) {
                if (solicitante.getRol() == Rol.ADMINISTRADOR) {
                    throw new ResponseStatusException(HttpStatus.CONFLICT,
                            "La administración debe transferirse antes de aprobar la baja.");
                }
                solicitante.setActivo(false);
                membresiaRepository.save(solicitante);
            }
            sincronizar(grupoId, cicloActivo(grupoId));
        }

        solicitud.setEstado(aprobar
                ? SolicitudGrupo.APROBADA
                : SolicitudGrupo.RECHAZADA);
        solicitud.setResueltaPor(administradorId);
        solicitud.setFechaResolucion(Instant.now());
        try {
            return respuesta(solicitudRepository.save(solicitud));
        } catch (DuplicateKeyException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Ya tenés una solicitud pendiente en este grupo.", e);
        }
    }

    @Transactional
    public void transferirAdministracion(
            String grupoId, String administradorId, String nuevoAdministradorId) {
        if (administradorId.equals(nuevoAdministradorId)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Elegí a otra persona del grupo.");
        }
        MembresiaGrupo administrador = exigirAdministrador(grupoId, administradorId);
        MembresiaGrupo nuevoAdministrador = membresiaActiva(
                grupoId, nuevoAdministradorId);
        if (solicitudRepository.existsByGrupoIdAndParticipanteIdAndEstado(
                grupoId, nuevoAdministradorId, SolicitudGrupo.PENDIENTE)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "No se puede transferir la administración mientras haya una solicitud pendiente de esa persona.");
        }
        administrador.setRol(Rol.PARTICIPANTE);
        nuevoAdministrador.setRol(Rol.ADMINISTRADOR);
        membresiaRepository.saveAll(List.of(administrador, nuevoAdministrador));
        sincronizar(grupoId, cicloActivo(grupoId));
    }

    public MembresiaRespuesta obtenerMiMembresia(
            String grupoId, String participanteId) {
        MembresiaGrupo membresia = membresiaRepository
                .findByGrupoIdAndParticipanteId(grupoId, participanteId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.FORBIDDEN, "No pertenecés a este grupo."));
        return new MembresiaRespuesta(
                grupoId, membresia.getRol().name(), membresia.getHijosIds(),
                membresia.isActivo());
    }

    private SolicitudRespuesta crearSolicitud(
            String grupoId, String participanteId, String tipo, List<String> hijosIds) {
        if (solicitudRepository.existsByGrupoIdAndParticipanteIdAndEstado(
                grupoId, participanteId, SolicitudGrupo.PENDIENTE)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Ya tenés una solicitud de este tipo pendiente.");
        }
        SolicitudGrupo solicitud = new SolicitudGrupo();
        solicitud.setGrupoId(grupoId);
        solicitud.setParticipanteId(participanteId);
        solicitud.setTipo(tipo);
        solicitud.setHijosIds(new ArrayList<>(hijosIds));
        return respuesta(solicitudRepository.save(solicitud));
    }

    private SolicitudRespuesta respuesta(SolicitudGrupo solicitud) {
        Participante participante = participanteRepository.findById(
                solicitud.getParticipanteId()).orElse(null);
        String nombre = participante == null
                ? "Cuenta no disponible"
                : participante.getNombre() + " " + participante.getApellido();
        String descripcion = SolicitudGrupo.CAMBIO_HIJOS.equals(solicitud.getTipo())
                ? "Solicita cambiar los hijos asociados al grupo."
                : "Solicita salir del grupo.";
        List<String> nombresHijos = participante == null
                || participante.getHijos() == null
                ? List.of()
                : participante.getHijos().stream()
                        .filter(h -> solicitud.getHijosIds().contains(h.getId()))
                        .map(Beneficiario::getNombre)
                        .toList();
        return new SolicitudRespuesta(
                solicitud.getGrupoId(), solicitud.getId(), solicitud.getTipo(),
                solicitud.getHijosIds(), solicitud.getEstado(),
                descripcion + " Solicitante: " + nombre,
                nombresHijos);
    }

    private boolean tieneDeudaPendiente(String grupoId, String participanteId) {
        return colectaRepository.findByGrupoId(grupoId)
                .stream()
                .filter(c -> c.getAportes() != null)
                .flatMap(c -> c.getAportes().stream())
                .anyMatch(a -> participanteId.equals(a.getPadreId())
                        && Boolean.TRUE.equals(a.getParticipa())
                        && !a.isPagado());
    }

    private void sincronizar(String grupoId, CicloLectivo ciclo) {
        if (ciclo != null) {
            colectaGrupoService.generarOSincronizar(grupoId, ciclo.getId());
        }
    }

    private CicloLectivo cicloActivo(String grupoId) {
        return cicloRepository.findByGrupoIdAndActivoTrue(grupoId).orElse(null);
    }

    private MembresiaGrupo exigirAdministrador(String grupoId, String participanteId) {
        MembresiaGrupo membresia = membresiaActiva(grupoId, participanteId);
        if (membresia.getRol() != Rol.ADMINISTRADOR) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Solo el administrador del grupo puede realizar esta acción.");
        }
        return membresia;
    }

    private MembresiaGrupo membresiaActiva(String grupoId, String participanteId) {
        return membresiaRepository.findByGrupoIdAndParticipanteId(
                        grupoId, participanteId)
                .filter(MembresiaGrupo::isActivo)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.FORBIDDEN, "No pertenecés a este grupo."));
    }

    private Participante participanteActivo(String participanteId) {
        return participanteRepository.findById(participanteId)
                .filter(Participante::isActivo)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.FORBIDDEN, "La cuenta no está disponible."));
    }

    private void validarHijos(Participante participante, List<String> hijosIds) {
        if (hijosIds == null || hijosIds.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "El grupo requiere al menos un hijo asociado.");
        }
        Set<String> unicos = new HashSet<>(hijosIds);
        if (unicos.size() != hijosIds.size()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "No se permiten hijos duplicados.");
        }
        if (participante.getHijos() == null
                || hijosIds.stream().anyMatch(id -> participante.getHijos().stream()
                        .noneMatch(h -> id.equals(h.getId())))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Todos los hijos deben pertenecer a tu cuenta.");
        }
    }

    public record SolicitudRespuesta(
            String grupoId,
            String solicitudId,
            String tipo,
            List<String> hijosIds,
            String estado,
            String descripcion,
            List<String> nombresHijos) {
    }

    public record MembresiaRespuesta(
            String grupoId, String rol, List<String> hijosIds, boolean activo) {
    }
}
