package com.colectaapp.backend.colectas;

import com.colectaapp.backend.colectas.RuedaDtos.ColectaDeLaRueda;
import com.colectaapp.backend.colectas.RuedaDtos.Familia;
import com.colectaapp.backend.colectas.RuedaDtos.RuedaResponse;
import com.colectaapp.backend.colectas.RuedaDtos.Voluntario;
import com.colectaapp.backend.participantes.Participante;
import com.colectaapp.backend.participantes.ParticipanteRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
public class ColectaService {

    private final ColectaRepository colectaRepository;
    private final CicloLectivoRepository cicloLectivoRepository;
    private final ParticipanteRepository participanteRepository;
    private final PostulacionVoluntarioRepository postulacionRepository;
    private final AsignacionRecaudadorService asignacionRecaudadorService;

    public ColectaService(
            ColectaRepository colectaRepository,
            CicloLectivoRepository cicloLectivoRepository,
            ParticipanteRepository participanteRepository,
            PostulacionVoluntarioRepository postulacionRepository,
            AsignacionRecaudadorService asignacionRecaudadorService) {

        this.colectaRepository = colectaRepository;
        this.cicloLectivoRepository = cicloLectivoRepository;
        this.participanteRepository = participanteRepository;
        this.postulacionRepository = postulacionRepository;
        this.asignacionRecaudadorService = asignacionRecaudadorService;
    }

    /**
     * Arma la rueda del año: una colecta por cada hijo de las familias activas,
     * ordenadas por fecha de cumple. Solo se puede hacer una vez por ciclo.
     */
    public void generarColectas(int anio, String primerVoluntarioId) {

        if (colectaRepository.existsByCicloLectivo(anio)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "La rueda de " + anio + " ya está armada"
            );
        }

        List<Participante> familias = participanteRepository.findByActivoTrue();
        exigirVoluntario(primerVoluntarioId, familias);

        List<ColectaPlanificada> plan = planificar(familias, primerVoluntarioId);
        if (plan.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Todavía no hay hijos cargados: la rueda no tendría ninguna colecta"
            );
        }

        cicloLectivoRepository.findByAnio(anio)
                .orElseGet(() -> cicloLectivoRepository.save(
                        new CicloLectivo(null, anio, true)
                ));

        for (int i = 0; i < plan.size(); i++) {
            ColectaPlanificada datos = plan.get(i);

            Colecta colecta = new Colecta();
            colecta.setCicloLectivo(anio);
            colecta.setBeneficiarioNombre(datos.beneficiarioNombre());
            colecta.setFechaCumpleanos(datos.fechaNacimiento().withYear(anio));
            colecta.setPadreId(datos.padreId());
            colecta.setRecaudadorId(datos.recaudadorId());
            colecta.setEsPrimeraVoluntaria(i == 0);
            colecta.setEstadoColecta("en_recaudacion");
            colecta.setActivo(true);
            colecta.setOrdenEnLaRueda(i + 1);

            colectaRepository.save(colecta);
        }
    }

    /**
     * La rueda para la pantalla de la organizadora. Si ya está armada, devuelve la real;
     * si no, una vista previa con el voluntario indicado (o, si no se indica, el titular).
     */
    public RuedaResponse obtenerRueda(int anio, String voluntarioId) {
        List<Participante> familias = participanteRepository.findByActivoTrue();
        Map<String, String> nombres = participanteRepository.findAll().stream()
                .collect(Collectors.toMap(Participante::getId, ColectaService::nombreCompleto, (a, b) -> a));

        List<Voluntario> voluntarios = postulacionRepository.findByCicloLectivo(anio).stream()
                .sorted(Comparator.comparingInt(
                        (PostulacionVoluntario p) -> "TITULAR".equals(p.getRol()) ? 0 : 1))
                .map(p -> new Voluntario(p.getParticipanteId(),
                        nombres.getOrDefault(p.getParticipanteId(), "Familia"), p.getRol()))
                .toList();

        List<Familia> listaFamilias = familias.stream()
                .map(f -> new Familia(f.getId(), nombreCompleto(f)))
                .sorted(Comparator.comparing(Familia::nombre))
                .toList();

        List<String> sinHijos = familias.stream()
                .filter(f -> f.getHijos() == null || f.getHijos().isEmpty())
                .map(ColectaService::nombreCompleto)
                .sorted()
                .toList();

        List<Colecta> armadas = colectaRepository.findByCicloLectivo(anio).stream()
                .filter(Colecta::isActivo)
                .sorted(Comparator.comparingInt(Colecta::getOrdenEnLaRueda))
                .toList();

        if (!armadas.isEmpty()) {
            List<ColectaDeLaRueda> colectas = new ArrayList<>();
            for (int i = 0; i < armadas.size(); i++) {
                Colecta c = armadas.get(i);
                // Turno cedido: no la recauda el voluntario ni la familia del cumple anterior.
                boolean cedido = i > 0 && !Objects.equals(c.getRecaudadorId(), armadas.get(i - 1).getPadreId());
                colectas.add(new ColectaDeLaRueda(
                        c.getOrdenEnLaRueda(), c.getBeneficiarioNombre(), c.getFechaCumpleanos(),
                        c.getPadreId(), nombres.getOrDefault(c.getPadreId(), "Familia"),
                        c.getRecaudadorId(), nombres.getOrDefault(c.getRecaudadorId(), "Familia"),
                        c.isEsPrimeraVoluntaria(), cedido));
            }
            return new RuedaResponse(anio, true, armadas.get(0).getRecaudadorId(),
                    voluntarios, listaFamilias, sinHijos, colectas, todaviaNoEmpezo(armadas));
        }

        String elegido = voluntarioId != null && !voluntarioId.isBlank()
                ? voluntarioId
                : voluntarios.isEmpty() ? null : voluntarios.get(0).participanteId();

        List<ColectaDeLaRueda> colectas = planificar(familias, elegido).stream()
                .map(p -> new ColectaDeLaRueda(
                        p.orden(), p.beneficiarioNombre(), p.fechaNacimiento().withYear(anio),
                        p.padreId(), nombres.getOrDefault(p.padreId(), "Familia"),
                        p.recaudadorId(), p.recaudadorId() == null ? null
                                : nombres.getOrDefault(p.recaudadorId(), "Familia"),
                        p.orden() == 1, p.turnoCedido()))
                .toList();

        return new RuedaResponse(anio, false, elegido, voluntarios, listaFamilias, sinHijos, colectas, false);
    }

    /**
     * Cambia quién recauda el primer cumple con la rueda ya armada (por ejemplo, el titular
     * avisa que no puede y pasa el suplente). Se recalculan los recaudadores con la misma
     * regla de rotación justa. Solo mientras ninguna colecta empezó a cobrarse.
     */
    public void cambiarVoluntario(int anio, String voluntarioId) {
        List<Colecta> armadas = colectaRepository.findByCicloLectivo(anio).stream()
                .filter(Colecta::isActivo)
                .sorted(Comparator.comparingInt(Colecta::getOrdenEnLaRueda))
                .toList();

        if (armadas.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "La rueda de " + anio + " todavía no está armada"
            );
        }
        if (!todaviaNoEmpezo(armadas)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Las colectas ya empezaron a cobrarse: el voluntario ya no se puede cambiar"
            );
        }
        exigirVoluntario(voluntarioId, participanteRepository.findByActivoTrue());

        List<String> padres = armadas.stream().map(Colecta::getPadreId).toList();
        var asignacion = asignacionRecaudadorService.asignarRecaudadores(padres, voluntarioId);
        for (int i = 0; i < armadas.size(); i++) {
            armadas.get(i).setRecaudadorId(asignacion.recaudadores().get(i));
            colectaRepository.save(armadas.get(i));
        }
    }

    /** true si la rueda del año está armada y alguna colecta ya se cerró o tiene pagos. */
    public boolean ruedaYaEmpezo(int anio) {
        List<Colecta> armadas = colectaRepository.findByCicloLectivo(anio).stream()
                .filter(Colecta::isActivo)
                .toList();
        return !armadas.isEmpty() && !todaviaNoEmpezo(armadas);
    }

    /** Quién recauda el primer cumple de la rueda armada, o null si todavía no está armada. */
    public String recaudadorDelPrimerCumple(int anio) {
        return colectaRepository.findByCicloLectivo(anio).stream()
                .filter(Colecta::isActivo)
                .min(Comparator.comparingInt(Colecta::getOrdenEnLaRueda))
                .map(Colecta::getRecaudadorId)
                .orElse(null);
    }

    /** Ninguna colecta cerrada ni con pagos registrados. */
    private static boolean todaviaNoEmpezo(List<Colecta> colectas) {
        return colectas.stream().noneMatch(c -> "cerrada".equals(c.getEstadoColecta())
                || (c.getAportes() != null && c.getAportes().stream().anyMatch(a -> a.isPagado())));
    }

    /** Ordena los cumples y asigna quién recauda cada uno (sin guardar nada). */
    private List<ColectaPlanificada> planificar(List<Participante> familias, String voluntarioId) {
        List<DatosColecta> datos = new ArrayList<>();
        for (Participante familia : familias) {
            if (familia.getHijos() == null) {
                continue;
            }
            for (var hijo : familia.getHijos()) {
                datos.add(new DatosColecta(familia.getId(), hijo.getNombre(), hijo.getFechaNacimiento()));
            }
        }

        datos.sort(Comparator
                .comparingInt((DatosColecta d) -> d.fechaNacimiento().getMonthValue())
                .thenComparingInt(d -> d.fechaNacimiento().getDayOfMonth())
                .thenComparing(DatosColecta::beneficiarioNombre));

        List<String> padres = datos.stream().map(DatosColecta::padreId).toList();
        var asignacion = asignacionRecaudadorService.asignarRecaudadores(padres, voluntarioId);

        List<ColectaPlanificada> plan = new ArrayList<>();
        for (int i = 0; i < datos.size(); i++) {
            DatosColecta d = datos.get(i);
            plan.add(new ColectaPlanificada(i + 1, d.padreId(), d.beneficiarioNombre(), d.fechaNacimiento(),
                    asignacion.recaudadores().get(i), i == asignacion.turnoCedido()));
        }
        return plan;
    }

    private static void exigirVoluntario(String voluntarioId, List<Participante> familias) {
        boolean existe = voluntarioId != null && familias.stream()
                .map(Participante::getId)
                .anyMatch(voluntarioId::equals);
        if (!existe) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Elegí qué familia recauda el primer cumple del año"
            );
        }
    }

    private static String nombreCompleto(Participante p) {
        String apellido = p.getApellido() == null ? "" : " " + p.getApellido();
        return (p.getNombre() == null ? "Familia" : p.getNombre()) + apellido;
    }

    private record DatosColecta(String padreId, String beneficiarioNombre, LocalDate fechaNacimiento) {
    }

    private record ColectaPlanificada(
            int orden,
            String padreId,
            String beneficiarioNombre,
            LocalDate fechaNacimiento,
            String recaudadorId,
            boolean turnoCedido) {
    }
}
