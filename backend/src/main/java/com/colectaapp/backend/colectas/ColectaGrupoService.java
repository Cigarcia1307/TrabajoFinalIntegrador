package com.colectaapp.backend.colectas;

import com.colectaapp.backend.auth.Rol;
import com.colectaapp.backend.grupos.Grupo;
import com.colectaapp.backend.grupos.GrupoRepository;
import com.colectaapp.backend.grupos.MembresiaGrupo;
import com.colectaapp.backend.grupos.MembresiaGrupoRepository;
import com.colectaapp.backend.indices.votacion.VotacionIndice;
import com.colectaapp.backend.indices.votacion.VotacionIndiceRepository;
import com.colectaapp.backend.participantes.Beneficiario;
import com.colectaapp.backend.participantes.Participante;
import com.colectaapp.backend.participantes.ParticipanteRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class ColectaGrupoService {

    private static final ZoneId ZONA_HORARIA =
            ZoneId.of("America/Argentina/Buenos_Aires");

    private final ColectaRepository colectaRepository;
    private final CicloLectivoRepository cicloRepository;
    private final GrupoRepository grupoRepository;
    private final MembresiaGrupoRepository membresiaRepository;
    private final ParticipanteRepository participanteRepository;
    private final VotacionIndiceRepository votacionRepository;
    private final AsignacionRecaudadorService asignacionRecaudadorService;

    public ColectaGrupoService(
            ColectaRepository colectaRepository,
            CicloLectivoRepository cicloRepository,
            GrupoRepository grupoRepository,
            MembresiaGrupoRepository membresiaRepository,
            ParticipanteRepository participanteRepository,
            VotacionIndiceRepository votacionRepository,
            AsignacionRecaudadorService asignacionRecaudadorService) {
        this.colectaRepository = colectaRepository;
        this.cicloRepository = cicloRepository;
        this.grupoRepository = grupoRepository;
        this.membresiaRepository = membresiaRepository;
        this.participanteRepository = participanteRepository;
        this.votacionRepository = votacionRepository;
        this.asignacionRecaudadorService = asignacionRecaudadorService;
    }

    @Transactional
    public List<Colecta> generarOSincronizar(String grupoId, String cicloId) {
        CicloLectivo ciclo = cicloRepository.findById(cicloId)
                .filter(c -> grupoId.equals(c.getGrupoId()))
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "El ciclo no pertenece al grupo"));
        VotacionIndice votacion = votacionRepository
                .findByGrupoIdAndCicloLectivoId(grupoId, cicloId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.CONFLICT, "El grupo todavía no tiene una votación"));
        if (!VotacionIndice.CERRADA.equals(votacion.getEstado())
                || votacion.getIndiceElegido() == null
                || votacion.getCantidadUnidades() == null) {
            return colectaRepository.findByGrupoIdAndCicloLectivoId(grupoId, cicloId);
        }

        List<MembresiaGrupo> miembros = membresiaRepository
                .findByGrupoIdAndActivoTrue(grupoId);
        List<Colecta> existentes = colectaRepository
                .findByGrupoIdAndCicloLectivoId(grupoId, cicloId);
        List<Cumpleanero> cumpleaneros = obtenerCumpleaneros(miembros, ciclo);
        if (miembros.stream().map(MembresiaGrupo::getParticipanteId).distinct().count() < 2) {
            desactivarNoAsociadas(existentes, cumpleaneros);
            return List.of();
        }

        grupoRepository.findById(grupoId)
                .filter(Grupo::isActivo)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "El grupo no existe o está inactivo"));
        String administradorId = miembros.stream()
                .filter(m -> m.getRol() == Rol.ADMINISTRADOR)
                .map(MembresiaGrupo::getParticipanteId)
                .findFirst()
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.CONFLICT, "El grupo no tiene un administrador activo"));

        cumpleaneros.sort(Comparator.comparing(Cumpleanero::fecha));
        if (cumpleaneros.stream().map(c -> c.participante().getId()).distinct().count() < 2) {
            desactivarNoAsociadas(existentes, cumpleaneros);
            return List.of();
        }

        Map<String, Colecta> porBeneficiario = new HashMap<>();
        existentes.forEach(c -> porBeneficiario.put(c.getBeneficiarioId(), c));

        List<Colecta> rueda = new ArrayList<>();
        Set<String> nuevas = new HashSet<>();
        for (Cumpleanero cumpleanero : cumpleaneros) {
            Colecta colecta = porBeneficiario.get(cumpleanero.beneficiario().getId());
            if (colecta == null) {
                nuevas.add(cumpleanero.beneficiario().getId());
                colecta = new Colecta();
                colecta.setGrupoId(grupoId);
                colecta.setCicloLectivoId(cicloId);
                colecta.setBeneficiarioId(cumpleanero.beneficiario().getId());
                colecta.setMontoIndividualPesos(0);
                colecta.setMontoTotalObjetivo(0);
                colecta.setEstadoColecta("en_recaudacion");
                colecta.setActivo(true);
            }
            colecta.setCicloLectivo(cumpleanero.fecha().getYear());
            colecta.setFechaCumpleanos(cumpleanero.fecha());
            colecta.setBeneficiarioNombre(cumpleanero.beneficiario().getNombre());
            colecta.setPadreId(cumpleanero.participante().getId());
            colecta.setEsPrimeraVoluntaria(false);
            colecta.setActivo(true);
            rueda.add(colecta);
        }

        List<String> padres = rueda.stream().map(Colecta::getPadreId).toList();
        for (int i = 0; i < rueda.size(); i++) {
            Colecta colecta = rueda.get(i);
            boolean yaRecaudo = colecta.getAportes() != null
                    && colecta.getAportes().stream().anyMatch(a -> a.isPagado());
            boolean nueva = nuevas.contains(colecta.getBeneficiarioId());
            boolean cumpleañosFuturo = !colecta.getFechaCumpleanos()
                    .isBefore(LocalDate.now(ZONA_HORARIA));
            if ((nueva || cumpleañosFuturo)
                    && !yaRecaudo
                    && !"cerrada".equals(colecta.getEstadoColecta())) {
                colecta.setRecaudadorId(asignacionRecaudadorService.asignarRecaudador(
                        i, padres, administradorId));
            }
            colecta.setOrdenEnLaRueda(i + 1);
        }

        Set<String> beneficiariosActuales = new HashSet<>();
        rueda.stream().map(Colecta::getBeneficiarioId)
                .forEach(beneficiariosActuales::add);
        desactivarNoAsociadas(existentes, beneficiariosActuales);
        return colectaRepository.saveAll(rueda);
    }

    private void desactivarNoAsociadas(
            List<Colecta> existentes, List<Cumpleanero> cumpleaneros) {
        Set<String> beneficiariosActuales = new HashSet<>();
        cumpleaneros.stream().map(c -> c.beneficiario().getId())
                .forEach(beneficiariosActuales::add);
        desactivarNoAsociadas(existentes, beneficiariosActuales);
    }

    private void desactivarNoAsociadas(
            List<Colecta> existentes, Set<String> beneficiariosActuales) {
        List<Colecta> aGuardar = new ArrayList<>();
        for (Colecta colecta : existentes) {
            if (beneficiariosActuales.contains(colecta.getBeneficiarioId())) {
                continue;
            }
            boolean conservaHistorial = "cerrada".equals(colecta.getEstadoColecta())
                    || (colecta.getAportes() != null
                    && colecta.getAportes().stream().anyMatch(a ->
                            a.isPagado()
                                    || (Boolean.TRUE.equals(a.getParticipa())
                                    && !a.isPagado())));
            if (colecta.isActivo() && !conservaHistorial) {
                colecta.setActivo(false);
                aGuardar.add(colecta);
            }
        }
        if (!aGuardar.isEmpty()) {
            colectaRepository.saveAll(aGuardar);
        }
    }

    private List<Cumpleanero> obtenerCumpleaneros(
            List<MembresiaGrupo> miembros, CicloLectivo ciclo) {
        List<Cumpleanero> resultado = new ArrayList<>();
        for (MembresiaGrupo membresia : miembros) {
            Participante participante = participanteRepository
                    .findById(membresia.getParticipanteId())
                    .filter(Participante::isActivo)
                    .orElse(null);
            if (participante == null || participante.getHijos() == null) {
                continue;
            }
            for (String hijoId : membresia.getHijosIds()) {
                participante.getHijos().stream()
                        .filter(h -> hijoId.equals(h.getId()))
                        .filter(h -> h.getFechaNacimiento() != null)
                        .findFirst()
                        .ifPresent(h -> fechaEnCiclo(h.getFechaNacimiento(), ciclo)
                                .ifPresent(fecha -> resultado.add(
                                        new Cumpleanero(participante, h, fecha))));
            }
        }
        return resultado;
    }

    private java.util.Optional<LocalDate> fechaEnCiclo(
            LocalDate nacimiento, CicloLectivo ciclo) {
        if (ciclo.getFechaInicio() == null || ciclo.getFechaFin() == null) {
            return java.util.Optional.empty();
        }
        for (int anio = ciclo.getFechaInicio().getYear();
                anio <= ciclo.getFechaFin().getYear(); anio++) {
            LocalDate fecha;
            try {
                fecha = LocalDate.of(anio, nacimiento.getMonthValue(), nacimiento.getDayOfMonth());
            } catch (DateTimeException e) {
                fecha = LocalDate.of(anio, 3, 1);
            }
            if (!fecha.isBefore(ciclo.getFechaInicio()) && !fecha.isAfter(ciclo.getFechaFin())) {
                return java.util.Optional.of(fecha);
            }
        }
        return java.util.Optional.empty();
    }

    private record Cumpleanero(
            Participante participante,
            Beneficiario beneficiario,
            LocalDate fecha) {
    }
}
