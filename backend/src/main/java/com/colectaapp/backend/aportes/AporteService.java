package com.colectaapp.backend.aportes;

import com.colectaapp.backend.aportes.AportesDtos.CambioAporte;
import com.colectaapp.backend.aportes.AportesDtos.ResumenColecta;
import com.colectaapp.backend.auth.Rol;
import com.colectaapp.backend.colectas.Colecta;
import com.colectaapp.backend.colectas.ColectaRepository;
import com.colectaapp.backend.participantes.Participante;
import com.colectaapp.backend.participantes.ParticipanteRepository;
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

    public AporteService(ColectaRepository colectaRepository, ParticipanteRepository participanteRepository) {
        this.colectaRepository = colectaRepository;
        this.participanteRepository = participanteRepository;
    }

    // ── Consultas ───────────────────────────────────────────────────────────

    /**
     * Recaudador: todos los aportes. Participante: una lista con su único aporte
     * (vacía si es el padre del cumpleañero, que no aporta a su propia colecta).
     */
    public List<Aporte> obtenerAportes(String colectaId, String emailUsuario) {
        Colecta colecta = colectaConAportes(colectaId);
        Participante usuario = usuarioDe(emailUsuario);
        String usuarioId = usuario.getId();
        // La organización también ve todos: es la que puede anular un pago confirmado.
        if (esRecaudador(colecta, usuarioId) || usuario.getRol() == Rol.ADMINISTRADOR) {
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

    // ── Cambios ─────────────────────────────────────────────────────────────

    /**
     * - participa: lo decide cada uno sobre sí mismo (o el recaudador).
     * - pagado = true: solo lo confirma el recaudador, y solo con el monto ya congelado.
     * - Un pago confirmado queda trabado: el recaudador no lo puede deshacer ni la familia
     *   cambiar su participación. Solo la organización lo puede anular (pagado = false),
     *   y a la familia le queda el aviso de cuándo se anuló.
     */
    public Aporte actualizar(String colectaId, String padreId, CambioAporte cambio, String emailUsuario) {
        Colecta colecta = colectaConAportes(colectaId);
        Participante usuario = usuarioDe(emailUsuario);
        String usuarioId = usuario.getId();
        boolean recaudador = esRecaudador(colecta, usuarioId);
        boolean organizacion = usuario.getRol() == Rol.ADMINISTRADOR;

        Aporte actual = colecta.getAportes().stream()
                .filter(a -> a.getPadreId().equals(padreId))
                .findFirst()
                .orElse(null);
        boolean anulacion = Boolean.FALSE.equals(cambio.pagado()) && actual != null && actual.isPagado();

        if (anulacion) {
            if (!organizacion) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                        "Un pago confirmado solo lo puede anular la organización");
            }
        } else {
            if (!recaudador && !padreId.equals(usuarioId)) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Solo podés modificar tu propio aporte");
            }
            if (cambio.pagado() != null && !recaudador) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Solo el recaudador registra pagos");
            }
            if (cambio.participa() != null && actual != null && actual.isPagado()) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "El pago ya está confirmado: para cambiarlo, hablá con la organización");
            }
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
            if (anulacion) {
                // Queda registrado para que la familia se entere.
                aporte.setPagoAnuladoEl(LocalDate.now().toString());
                aporte.setTransferenciaInformadaEl(null);
            } else if (pagado) {
                aporte.setPagoAnuladoEl(null);
            }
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

    /**
     * La familia avisa que ya transfirió (con el número de operación, si lo tiene).
     * El pago queda pendiente de que el recaudador lo confirme.
     */
    public Aporte informarTransferencia(String colectaId, String padreId, String numeroOperacion, String emailUsuario) {
        Colecta colecta = colectaConAportes(colectaId);
        if (!padreId.equals(idDe(emailUsuario))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Solo podés avisar tu propia transferencia");
        }
        if (CERRADA.equals(colecta.getEstadoColecta())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "La colecta ya está cerrada");
        }
        if (colecta.getMontoIndividualPesos() <= 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "El monto todavía no está fijado: se fija el día hábil anterior al cumple");
        }
        Aporte aporte = colecta.getAportes().stream()
                .filter(a -> a.getPadreId().equals(padreId))
                .findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Aporte no encontrado"));
        if (aporte.isPagado()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Tu pago ya está confirmado");
        }

        String numero = numeroOperacion == null ? "" : numeroOperacion.trim();
        aporte.setParticipa(true);
        aporte.setTransferenciaInformadaEl(LocalDate.now().toString());
        aporte.setNumeroOperacion(numero.isEmpty() ? null : numero.substring(0, Math.min(numero.length(), 40)));
        colectaRepository.save(colecta);
        return aporte;
    }

    // ── Cierre ──────────────────────────────────────────────────────────────

    /** Días después del cumple en que la colecta se cierra sola, aunque falten pagos. */
    public static final int DIAS_HASTA_EL_CIERRE = 30;
    static final String CERRADA = "cerrada";
    static final String POR_TODOS_PAGARON = "todos_pagaron";
    static final String POR_PLAZO = "plazo";
    static final String POR_RECAUDADOR = "recaudador";

    /**
     * El recaudador cierra la colecta (por ejemplo, porque ya compró el regalo).
     * Solo con el monto fijado: antes no hay nada que cobrar.
     */
    public Colecta cerrarPorRecaudador(String colectaId, String emailUsuario) {
        Colecta colecta = colectaConAportes(colectaId);
        exigirRecaudador(colecta, idDe(emailUsuario), "Solo el recaudador puede cerrar la colecta");
        if (CERRADA.equals(colecta.getEstadoColecta())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "La colecta ya está cerrada");
        }
        if (colecta.getMontoIndividualPesos() <= 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Todavía no se fijó el monto: la colecta se puede cerrar desde el día anterior al cumple");
        }
        return cerrar(colecta, POR_RECAUDADOR, LocalDate.now());
    }

    /**
     * Cierre automático (lo corre CierreColectasScheduler una vez por día):
     * - cuando todos los que participan pagaron y nadie quedó sin decidir, o
     * - a los 30 días del cumple, aunque falten pagos.
     *
     * @return cuántas colectas se cerraron
     */
    public int cerrarColectasQueCorresponde(LocalDate hoy) {
        int cerradas = 0;
        for (Colecta abierta : colectaRepository.findAll()) {
            if (!abierta.isActivo() || CERRADA.equals(abierta.getEstadoColecta())
                    || abierta.getFechaCumpleanos() == null) {
                continue;
            }
            Colecta colecta = colectaConAportes(abierta.getId());
            String motivo = motivoDeCierre(colecta, hoy);
            if (motivo != null) {
                cerrar(colecta, motivo, hoy);
                cerradas++;
            }
        }
        return cerradas;
    }

    /** Por qué correspondería cerrar la colecta hoy, o null si sigue abierta. */
    static String motivoDeCierre(Colecta colecta, LocalDate hoy) {
        if (!hoy.isBefore(colecta.getFechaCumpleanos().plusDays(DIAS_HASTA_EL_CIERRE))) {
            return POR_PLAZO;
        }
        boolean montoFijado = colecta.getMontoIndividualPesos() > 0;
        boolean todosDecidieron = colecta.getAportes().stream().allMatch(a -> a.getParticipa() != null);
        boolean todosPagaron = colecta.getAportes().stream()
                .filter(a -> Boolean.TRUE.equals(a.getParticipa()))
                .allMatch(Aporte::isPagado);
        return montoFijado && todosDecidieron && todosPagaron ? POR_TODOS_PAGARON : null;
    }

    /**
     * Cierra la colecta. Quien participaba y no pagó queda así registrado (participa y no pagado);
     * quien nunca eligió queda como que no participó.
     */
    private Colecta cerrar(Colecta colecta, String motivo, LocalDate dia) {
        for (Aporte aporte : colecta.getAportes()) {
            if (aporte.getParticipa() == null) {
                aporte.setParticipa(false);
            }
        }
        colecta.setEstadoColecta(CERRADA);
        colecta.setFechaCierre(dia);
        colecta.setMotivoCierre(motivo);
        return colectaRepository.save(colecta);
    }

    // ── Ayudas ──────────────────────────────────────────────────────────────

    /**
     * La colecta con sus aportes completos. Las colectas que genera el Módulo 3 nacen
     * sin aportes: la primera vez que se consultan, se crea uno por cada participante
     * activo, menos el padre del cumpleañero (que no aporta a la colecta de su hijo).
     * Si después se suma un participante nuevo, también se le agrega su aporte.
     */
    private Colecta colectaConAportes(String colectaId) {
        Colecta colecta = colectaRepository.findById(colectaId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Colecta no encontrada"));

        Set<String> yaTienen = colecta.getAportes().stream().map(Aporte::getPadreId).collect(Collectors.toSet());
        List<Aporte> faltantes = participanteRepository.findByActivoTrue().stream()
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

    private Participante usuarioDe(String email) {
        return participanteRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Usuario no encontrado"));
    }

    private String idDe(String email) {
        return participanteRepository.findByEmail(email)
                .map(Participante::getId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Usuario no encontrado"));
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
