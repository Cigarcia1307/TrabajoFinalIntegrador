package com.colectaapp.backend.aportes;

import com.colectaapp.backend.aportes.AportesDtos.CambioAporte;
import com.colectaapp.backend.aportes.AportesDtos.ResumenColecta;
import com.colectaapp.backend.colectas.Colecta;
import com.colectaapp.backend.colectas.ColectaRepository;
import com.colectaapp.backend.grupos.MembresiaGrupoRepository;
import com.colectaapp.backend.participantes.Participante;
import com.colectaapp.backend.participantes.ParticipanteRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Módulo 6 · Aportes y Pagos.
 *
 * REGLA DE VISIBILIDAD (README, "Decisiones de diseño cerradas"): dentro de una colecta,
 * cada participante ve SOLO su propio aporte; el recaudador de ESA colecta (recaudador_id)
 * ve el de todos y el resumen. Se compara el usuario logueado contra recaudador_id,
 * no contra un rol genérico, y se aplica siempre acá, en el backend.
 */
@Service
public class AporteService {

    private final ColectaRepository colectaRepository;
    private final ParticipanteRepository participanteRepository;
    private MembresiaGrupoRepository membresiaGrupoRepository;

    public AporteService(ColectaRepository colectaRepository, ParticipanteRepository participanteRepository) {
        this.colectaRepository = colectaRepository;
        this.participanteRepository = participanteRepository;
    }

    @Autowired
    public AporteService(
            ColectaRepository colectaRepository,
            ParticipanteRepository participanteRepository,
            MembresiaGrupoRepository membresiaGrupoRepository) {
        this(colectaRepository, participanteRepository);
        this.membresiaGrupoRepository = membresiaGrupoRepository;
    }

    // ── Consultas ───────────────────────────────────────────────────────────

    /**
     * Recaudador: todos los aportes. Participante: una lista con su único aporte
     * (vacía si es el padre del cumpleañero, que no aporta a su propia colecta).
     */
    public List<Aporte> obtenerAportes(String colectaId, String emailUsuario) {
        Colecta colecta = colectaConAportes(colectaId);
        String usuarioId = idDe(emailUsuario);
        if (esRecaudador(colecta, usuarioId)) {
            return colecta.getAportes();
        }
        return colecta.getAportes().stream().filter(a -> a.getPadreId().equals(usuarioId)).toList();
    }

    /** Solo el recaudador: recaudado vs. objetivo y conteos. */
    public ResumenColecta obtenerResumen(String colectaId, String emailUsuario) {
        Colecta colecta = colectaConAportes(colectaId);
        exigirRecaudador(colecta, idDe(emailUsuario), "Solo el recaudador ve el resumen");

        List<Aporte> aportes = colecta.getAportes();
        List<Aporte> participan = aportes.stream().filter(a -> Boolean.TRUE.equals(a.getParticipa())).toList();
        return new ResumenColecta(
                colecta.getId(),
                aportes.stream().mapToDouble(Aporte::getMontoPagado).sum(),
                colecta.getMontoTotalObjetivo(),
                participan.size(),
                (int) participan.stream().filter(Aporte::isPagado).count(),
                (int) participan.stream().filter(a -> !a.isPagado()).count(),
                (int) aportes.stream().filter(a -> a.getParticipa() == null).count());
    }

    /** Solo el recaudador: quiénes participan y todavía no pagaron. */
    public List<Aporte> obtenerDeudaPendiente(String colectaId, String emailUsuario) {
        Colecta colecta = colectaConAportes(colectaId);
        exigirRecaudador(colecta, idDe(emailUsuario), "Solo el recaudador ve la deuda pendiente");
        return colecta.getAportes().stream()
                .filter(a -> Boolean.TRUE.equals(a.getParticipa()) && !a.isPagado())
                .toList();
    }

    public List<Aporte> obtenerAportesGrupo(
            String grupoId, String cicloLectivoId, String colectaId, String emailUsuario) {
        Colecta colecta = colectaGrupo(colectaId, grupoId, cicloLectivoId);
        String usuarioId = idDeActivo(emailUsuario);
        boolean miembroActivo = esMembresiaActiva(grupoId, usuarioId);
        if (!miembroActivo && colecta.getAportes().stream()
                .noneMatch(a -> usuarioId.equals(a.getPadreId()))) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN, "No pertenece al grupo ni tiene aportes registrados");
        }
        List<Aporte> aportes = miembroActivo
                ? colectaConAportesGrupo(colecta, grupoId)
                : colecta.getAportes();
        if (miembroActivo && esRecaudador(colecta, usuarioId)) {
            return aportes;
        }
        return aportes.stream()
                .filter(a -> a.getPadreId().equals(usuarioId))
                .toList();
    }

    public Aporte actualizarGrupo(
            String grupoId,
            String cicloLectivoId,
            String colectaId,
            String padreId,
            CambioAporte cambio,
            String emailUsuario) {
        Colecta colecta = colectaGrupo(colectaId, grupoId, cicloLectivoId);
        String usuarioId = idDeActivo(emailUsuario);
        if (!esMembresiaActiva(grupoId, usuarioId)) {
            boolean tieneAportePendiente = colecta.getAportes().stream()
                    .anyMatch(a -> usuarioId.equals(a.getPadreId())
                            && Boolean.TRUE.equals(a.getParticipa())
                            && !a.isPagado());
            if (!usuarioId.equals(padreId)
                    || !Boolean.TRUE.equals(cambio.pagado())
                    || cambio.participa() != null
                    || !tieneAportePendiente) {
                throw new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "Una cuenta que salió del grupo solo puede saldar sus aportes pendientes");
            }
        }
        return actualizarAporte(colecta, padreId, cambio, usuarioId);
    }

    public ResumenColecta obtenerResumenGrupo(
            String grupoId, String cicloLectivoId, String colectaId, String emailUsuario) {
        Colecta colecta = colectaGrupo(colectaId, grupoId, cicloLectivoId);
        String usuarioId = validarMembresiaActiva(grupoId, emailUsuario);
        exigirRecaudador(colecta, usuarioId, "Solo el recaudador ve el resumen");
        colectaConAportesGrupo(colecta, grupoId);
        return resumir(colecta);
    }

    public List<Aporte> obtenerDeudaPendienteGrupo(
            String grupoId, String cicloLectivoId, String colectaId, String emailUsuario) {
        Colecta colecta = colectaGrupo(colectaId, grupoId, cicloLectivoId);
        String usuarioId = validarMembresiaActiva(grupoId, emailUsuario);
        exigirRecaudador(colecta, usuarioId, "Solo el recaudador ve la deuda pendiente");
        return colectaConAportesGrupo(colecta, grupoId).stream()
                .filter(a -> Boolean.TRUE.equals(a.getParticipa()) && !a.isPagado())
                .toList();
    }

    // ── Cambios ─────────────────────────────────────────────────────────────

    /**
     * - participa: lo decide cada uno sobre sí mismo (o el recaudador).
     * - pagado: solo lo marca el recaudador, y solo con el monto ya congelado.
     */
    public Aporte actualizar(String colectaId, String padreId, CambioAporte cambio, String emailUsuario) {
        Colecta colecta = colectaConAportes(colectaId);
        String usuarioId = idDe(emailUsuario);
        return actualizarAporte(colecta, padreId, cambio, usuarioId);
    }

    private Aporte actualizarAporte(
            Colecta colecta, String padreId, CambioAporte cambio, String usuarioId) {
        boolean recaudador = esRecaudador(colecta, usuarioId);

        if (!recaudador && !padreId.equals(usuarioId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Solo podés modificar tu propio aporte");
        }
        if (cambio.pagado() != null && !recaudador) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Solo el recaudador registra pagos");
        }
        if ("cerrada".equals(colecta.getEstadoColecta())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "La colecta ya está cerrada");
        }
        if (Boolean.TRUE.equals(cambio.pagado()) && colecta.getMontoIndividualPesos() <= 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "El monto todavía no está congelado: no se pueden registrar pagos");
        }

        Aporte aporte = colecta.getAportes().stream()
                .filter(a -> a.getPadreId().equals(padreId))
                .findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Aporte no encontrado"));

        if (cambio.participa() != null) {
            aporte.setParticipa(cambio.participa());
            if (!cambio.participa()) {
                // Si decide no participar, no puede quedar como pagado.
                aporte.setPagado(false);
                aporte.setMontoPagado(0);
                aporte.setFechaPago(null);
            }
        }
        if (cambio.pagado() != null) {
            boolean pagado = cambio.pagado();
            aporte.setPagado(pagado);
            if (pagado) {
                aporte.setParticipa(true); // si pagó, participa
            }
            aporte.setMontoPagado(pagado ? colecta.getMontoIndividualPesos() : 0);
            aporte.setFechaPago(pagado ? LocalDate.now().toString() : null);
        }

        colectaRepository.save(colecta);
        return aporte;
    }

    // ── Ayudas ──────────────────────────────────────────────────────────────

    /**
     * La colecta con sus aportes completos. Las colectas que genera el Módulo 3 nacen
     * sin aportes: la primera vez que se consultan, se crea uno por cada participante
     * activo, menos el padre del cumpleañero (que no aporta a la colecta de su hijo).
     * Si después se suma un participante nuevo, también se le agrega su aporte.
     */
    private Colecta colectaConAportes(String colectaId) {
        Colecta colecta = colectaRepository.findLegadaById(colectaId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Colecta no encontrada"));

        Set<String> yaTienen = colecta.getAportes().stream().map(Aporte::getPadreId).collect(Collectors.toSet());
        List<Aporte> faltantes = participanteRepository.findByActivoTrueAndAccesoLegadoTrue().stream()
                .map(Participante::getId)
                .filter(id -> !id.equals(colecta.getPadreId()) && !yaTienen.contains(id))
                .map(Aporte::nuevo)
                .toList();

        // Solo en colectas abiertas: una colecta cerrada no suma participantes nuevos.
        if (!faltantes.isEmpty() && !"cerrada".equals(colecta.getEstadoColecta())) {
            colecta.getAportes().addAll(faltantes);
            colectaRepository.save(colecta);
        }
        return colecta;
    }

    private Colecta colectaGrupo(
            String colectaId, String grupoId, String cicloLectivoId) {
        if (membresiaGrupoRepository == null) {
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "El soporte multigrupo no está disponible");
        }
        Colecta colecta = colectaRepository.findById(colectaId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Colecta no encontrada"));
        if (!grupoId.equals(colecta.getGrupoId())
                || !cicloLectivoId.equals(colecta.getCicloLectivoId())) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "La colecta no pertenece al grupo y ciclo indicados");
        }
        return colecta;
    }

    private String validarMembresiaActiva(String grupoId, String emailUsuario) {
        Participante participante = participanteRepository.findByEmail(emailUsuario)
                .filter(Participante::isActivo)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED, "Usuario no encontrado"));
        membresiaGrupoRepository
                .findByGrupoIdAndParticipanteId(grupoId, participante.getId())
                .filter(m -> m.isActivo())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.FORBIDDEN, "No pertenece al grupo"));
        return participante.getId();
    }

    private boolean esMembresiaActiva(String grupoId, String participanteId) {
        return membresiaGrupoRepository
                .findByGrupoIdAndParticipanteId(grupoId, participanteId)
                .filter(m -> m.isActivo())
                .isPresent();
    }

    private List<Aporte> colectaConAportesGrupo(Colecta colecta, String grupoId) {
        Set<String> yaTienen = colecta.getAportes().stream()
                .map(Aporte::getPadreId)
                .collect(Collectors.toSet());
        List<String> miembros = membresiaGrupoRepository
                .findByGrupoIdAndActivoTrue(grupoId)
                .stream()
                .map(m -> m.getParticipanteId())
                .toList();
        List<Aporte> faltantes = miembros.stream()
                .filter(id -> !id.equals(colecta.getPadreId()))
                .filter(id -> !yaTienen.contains(id))
                .map(Aporte::nuevo)
                .toList();
        if (!faltantes.isEmpty() && !"cerrada".equals(colecta.getEstadoColecta())) {
            colecta.getAportes().addAll(faltantes);
            colectaRepository.save(colecta);
        }
        return colecta.getAportes();
    }

    private ResumenColecta resumir(Colecta colecta) {
        List<Aporte> aportes = colecta.getAportes();
        List<Aporte> participan = aportes.stream()
                .filter(a -> Boolean.TRUE.equals(a.getParticipa()))
                .toList();
        return new ResumenColecta(
                colecta.getId(),
                aportes.stream().mapToDouble(Aporte::getMontoPagado).sum(),
                colecta.getMontoTotalObjetivo(),
                participan.size(),
                (int) participan.stream().filter(Aporte::isPagado).count(),
                (int) participan.stream().filter(a -> !a.isPagado()).count(),
                (int) aportes.stream().filter(a -> a.getParticipa() == null).count());
    }

    private String idDe(String email) {
        return participanteRepository.findByEmail(email)
                .map(Participante::getId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Usuario no encontrado"));
    }

    private String idDeActivo(String email) {
        return participanteRepository.findByEmail(email)
                .filter(Participante::isActivo)
                .map(Participante::getId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED, "Usuario no encontrado o inactivo"));
    }

    private static boolean esRecaudador(Colecta colecta, String usuarioId) {
        return usuarioId.equals(colecta.getRecaudadorId());
    }

    private static void exigirRecaudador(Colecta colecta, String usuarioId, String mensaje) {
        if (!esRecaudador(colecta, usuarioId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, mensaje);
        }
    }
}
