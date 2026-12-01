package com.colectaapp.backend.colectas;

import com.colectaapp.backend.grupos.Grupo;
import com.colectaapp.backend.grupos.GrupoRepository;
import com.colectaapp.backend.grupos.MembresiaGrupo;
import com.colectaapp.backend.grupos.MembresiaGrupoRepository;
import com.colectaapp.backend.participantes.Beneficiario;
import com.colectaapp.backend.participantes.Participante;
import com.colectaapp.backend.participantes.ParticipanteRepository;
import com.mongodb.client.result.UpdateResult;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Component;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Component
@Profile("migrar-historico-multigrupos")
public class MigracionHistoricoColectas implements ApplicationRunner {

    private static final String BASE_PRUEBAS =
            "gestion_cumpleanos_multigrupos_test";

    private final MongoTemplate mongoTemplate;
    private final ColectaRepository colectaRepository;
    private final CicloLectivoRepository cicloRepository;
    private final GrupoRepository grupoRepository;
    private final MembresiaGrupoRepository membresiaRepository;
    private final ParticipanteRepository participanteRepository;

    public MigracionHistoricoColectas(
            MongoTemplate mongoTemplate,
            ColectaRepository colectaRepository,
            CicloLectivoRepository cicloRepository,
            GrupoRepository grupoRepository,
            MembresiaGrupoRepository membresiaRepository,
            ParticipanteRepository participanteRepository) {
        this.mongoTemplate = mongoTemplate;
        this.colectaRepository = colectaRepository;
        this.cicloRepository = cicloRepository;
        this.grupoRepository = grupoRepository;
        this.membresiaRepository = membresiaRepository;
        this.participanteRepository = participanteRepository;
    }

    @Override
    public void run(ApplicationArguments args) {
        String base = mongoTemplate.getDb().getName();
        if (!BASE_PRUEBAS.equals(base)) {
            throw new IllegalStateException(
                    "La migración solo puede ejecutarse en la base de pruebas.");
        }

        boolean ejecutar = args.containsOption("execute");
        Map<String, Participante> participantes = new HashMap<>();
        participanteRepository.findAll().forEach(p -> participantes.put(p.getId(), p));

        Map<String, Grupo> gruposActivos = new HashMap<>();
        grupoRepository.findAll().stream()
                .filter(Grupo::isActivo)
                .forEach(g -> gruposActivos.put(g.getId(), g));

        Map<String, Set<String>> gruposPorParticipante =
                new HashMap<>();
        for (MembresiaGrupo membresia : membresiaRepository.findAll()) {
            if (gruposActivos.containsKey(membresia.getGrupoId())) {
                gruposPorParticipante.computeIfAbsent(
                        membresia.getParticipanteId(), ignored -> new HashSet<>())
                        .add(membresia.getGrupoId());
            }
        }

        Map<String, List<CicloLectivo>> ciclosPorGrupo = new HashMap<>();
        cicloRepository.findAll().stream()
                .filter(c -> c.getGrupoId() != null)
                .forEach(c -> ciclosPorGrupo.computeIfAbsent(
                        c.getGrupoId(), ignored -> new ArrayList<>()).add(c));
        Map<String, Ubicacion> mapeosManuales = cargarMapeos(args);

        int vinculables = 0;
        int migradas = 0;
        int ambiguas = 0;
        int yaVinculadas = 0;
        for (Colecta colecta : colectaRepository.findAllLegadas()) {
            Resolucion resolucion = resolver(
                    colecta, participantes, gruposPorParticipante, ciclosPorGrupo);
            if (mapeosManuales.containsKey(colecta.getId())) {
                resolucion = validarMapeoManual(
                        colecta, mapeosManuales.get(colecta.getId()),
                        participantes, gruposPorParticipante, ciclosPorGrupo);
            }
            if (resolucion.ubicacion() == null) {
                ambiguas++;
                System.out.printf("REVISAR colecta=%s motivo=%s%n",
                        colecta.getId(), resolucion.motivo());
                continue;
            }
            Ubicacion ubicacion = resolucion.ubicacion();
            if (colectaRepository
                    .findByGrupoIdAndCicloLectivoIdAndBeneficiarioId(
                            ubicacion.grupoId(), ubicacion.cicloId(),
                            ubicacion.beneficiarioId())
                    .isPresent()) {
                yaVinculadas++;
                System.out.printf("OMITIR colecta=%s motivo=beneficiario_ya_tiene_colecta%n",
                        colecta.getId());
                continue;
            }

            vinculables++;
            if (ejecutar) {
                UpdateResult resultado = mongoTemplate.updateFirst(
                        Query.query(Criteria.where("_id").is(colecta.getId())
                                .and("grupo_id").is(null)),
                        new Update()
                                .set("grupo_id", ubicacion.grupoId())
                                .set("ciclo_lectivo_id", ubicacion.cicloId())
                                .set("beneficiario_id", ubicacion.beneficiarioId()),
                        Colecta.class);
                if (resultado.getModifiedCount() != 1) {
                    throw new IllegalStateException(
                            "La colecta cambió durante la migración: "
                                    + colecta.getId());
                }
                migradas++;
            } else {
                System.out.printf(
                        "LISTA colecta=%s grupo=%s ciclo=%s beneficiario=%s%n",
                        colecta.getId(), ubicacion.grupoId(),
                        ubicacion.cicloId(), ubicacion.beneficiarioId());
            }
        }

        System.out.printf(
                "Migración histórica: modo=%s vinculables=%d migradas=%d ambiguas=%d duplicadas=%d%n",
                ejecutar ? "ejecución" : "simulación",
                vinculables, migradas, ambiguas, yaVinculadas);
        if (!ejecutar && vinculables > 0) {
            System.out.println(
                    "Revisá el mapeo y repetí el comando agregando --execute para aplicar los vínculos.");
        }
    }

    private Map<String, Ubicacion> cargarMapeos(ApplicationArguments args) {
        List<String> rutas = args.getOptionValues("mapping");
        if (rutas == null || rutas.isEmpty()) {
            return Map.of();
        }
        if (rutas.size() != 1) {
            throw new IllegalArgumentException(
                    "Indicá un solo archivo con --mapping=ruta");
        }
        try {
            Map<String, Ubicacion> resultado = new HashMap<>();
            List<String> lineas = Files.readAllLines(Path.of(rutas.get(0)));
            for (int indice = 0; indice < lineas.size(); indice++) {
                String linea = lineas.get(indice).trim();
                if (linea.isEmpty()
                        || (indice == 0 && linea.equalsIgnoreCase(
                                "colectaId,grupoId,cicloLectivoId,beneficiarioId"))) {
                    continue;
                }
                String[] columnas = linea.split(",", -1);
                if (columnas.length != 4
                        || java.util.Arrays.stream(columnas).anyMatch(String::isBlank)) {
                    throw new IllegalArgumentException(
                            "Mapeo incompleto en la línea " + (indice + 1));
                }
                Ubicacion anterior = resultado.putIfAbsent(
                        columnas[0].trim(),
                        new Ubicacion(
                                columnas[1].trim(),
                                columnas[2].trim(),
                                columnas[3].trim()));
                if (anterior != null) {
                    throw new IllegalArgumentException(
                            "Colecta repetida en el archivo de mapeo: "
                                    + columnas[0].trim());
                }
            }
            return resultado;
        } catch (java.io.IOException e) {
            throw new IllegalArgumentException(
                    "No se pudo leer el archivo de mapeo.", e);
        }
    }

    private Resolucion validarMapeoManual(
            Colecta colecta,
            Ubicacion ubicacion,
            Map<String, Participante> participantes,
            Map<String, Set<String>> gruposPorParticipante,
            Map<String, List<CicloLectivo>> ciclosPorGrupo) {
        if (colecta.getFechaCumpleanos() == null
                || colecta.getPadreId() == null
                || colecta.getBeneficiarioNombre() == null
                || ubicacion.grupoId() == null
                || ubicacion.cicloId() == null
                || ubicacion.beneficiarioId() == null) {
            return Resolucion.rechazada("datos_incompletos");
        }
        if (!gruposPorParticipante.containsKey(colecta.getPadreId())
                || !gruposPorParticipante.get(colecta.getPadreId())
                        .contains(ubicacion.grupoId())) {
            return Resolucion.rechazada("padre_sin_membresia_en_grupo_indicado");
        }
        Set<String> involucrados = new HashSet<>();
        if (colecta.getRecaudadorId() != null) {
            involucrados.add(colecta.getRecaudadorId());
        }
        if (colecta.getAportes() != null) {
            colecta.getAportes().stream()
                    .map(a -> a.getPadreId())
                    .filter(id -> id != null && !id.isBlank())
                    .forEach(involucrados::add);
        }
        if (involucrados.stream().anyMatch(id ->
                !gruposPorParticipante.getOrDefault(id, Set.of())
                        .contains(ubicacion.grupoId()))) {
            return Resolucion.rechazada("participante_sin_membresia_en_grupo_indicado");
        }
        boolean cicloCompatible = ciclosPorGrupo
                .getOrDefault(ubicacion.grupoId(), List.of()).stream()
                .anyMatch(c -> ubicacion.cicloId().equals(c.getId())
                        && c.getFechaInicio() != null
                        && c.getFechaFin() != null
                        && !colecta.getFechaCumpleanos().isBefore(c.getFechaInicio())
                        && !colecta.getFechaCumpleanos().isAfter(c.getFechaFin()));
        if (!cicloCompatible) {
            return Resolucion.rechazada("ciclo_no_pertenece_o_fecha_fuera_de_rango");
        }
        Participante padre = participantes.get(colecta.getPadreId());
        boolean beneficiarioValido = padre != null && padre.getHijos() != null
                && padre.getHijos().stream()
                        .filter(h -> ubicacion.beneficiarioId().equals(h.getId()))
                        .anyMatch(h -> h.getNombre() != null
                                && h.getNombre().trim().equalsIgnoreCase(
                                        colecta.getBeneficiarioNombre().trim())
                                && coincideFecha(h, colecta.getFechaCumpleanos()));
        return beneficiarioValido
                ? Resolucion.aceptada(ubicacion)
                : Resolucion.rechazada("beneficiario_no_pertenece_al_padre");
    }

    private Resolucion resolver(
            Colecta colecta,
            Map<String, Participante> participantes,
            Map<String, Set<String>> gruposPorParticipante,
            Map<String, List<CicloLectivo>> ciclosPorGrupo) {
        if (colecta.getFechaCumpleanos() == null
                || colecta.getPadreId() == null
                || colecta.getBeneficiarioNombre() == null
                || colecta.getBeneficiarioNombre().isBlank()) {
            return Resolucion.rechazada("datos_incompletos");
        }

        Set<String> involucrados = new HashSet<>();
        involucrados.add(colecta.getPadreId());
        if (colecta.getRecaudadorId() != null) {
            involucrados.add(colecta.getRecaudadorId());
        }
        if (colecta.getAportes() != null) {
            colecta.getAportes().stream()
                    .map(a -> a.getPadreId())
                    .filter(id -> id != null && !id.isBlank())
                    .forEach(involucrados::add);
        }

        Set<String> gruposCandidatos = null;
        for (String participanteId : involucrados) {
            Set<String> grupos = gruposPorParticipante.get(participanteId);
            if (grupos == null || grupos.isEmpty()) {
                return Resolucion.rechazada("participante_sin_membresia");
            }
            if (gruposCandidatos == null) {
                gruposCandidatos = new HashSet<>(grupos);
            } else {
                gruposCandidatos.retainAll(grupos);
            }
        }
        if (gruposCandidatos == null || gruposCandidatos.size() != 1) {
            return Resolucion.rechazada(
                    gruposCandidatos == null || gruposCandidatos.isEmpty()
                            ? "sin_grupo_comun"
                            : "varios_grupos_posibles");
        }

        String grupoId = gruposCandidatos.iterator().next();
        List<CicloLectivo> ciclos = ciclosPorGrupo.getOrDefault(grupoId, List.of())
                .stream()
                .filter(c -> c.getFechaInicio() != null && c.getFechaFin() != null)
                .filter(c -> !colecta.getFechaCumpleanos().isBefore(c.getFechaInicio())
                        && !colecta.getFechaCumpleanos().isAfter(c.getFechaFin()))
                .toList();
        if (ciclos.size() != 1) {
            return Resolucion.rechazada(
                    ciclos.isEmpty() ? "sin_ciclo_compatible" : "varios_ciclos_posibles");
        }

        Participante padre = participantes.get(colecta.getPadreId());
        if (padre == null || padre.getHijos() == null) {
            return Resolucion.rechazada("padre_o_hijos_no_encontrados");
        }
        List<Beneficiario> beneficiarios = padre.getHijos().stream()
                .filter(h -> h.getId() != null)
                .filter(h -> h.getNombre() != null
                        && h.getNombre().trim().equalsIgnoreCase(
                                colecta.getBeneficiarioNombre().trim()))
                .filter(h -> coincideFecha(h, colecta.getFechaCumpleanos()))
                .toList();
        if (beneficiarios.size() != 1) {
            return Resolucion.rechazada(
                    beneficiarios.isEmpty()
                            ? "beneficiario_no_identificado"
                            : "beneficiario_ambiguo");
        }

        return Resolucion.aceptada(new Ubicacion(
                grupoId, ciclos.get(0).getId(), beneficiarios.get(0).getId()));
    }

    private static boolean coincideFecha(
            Beneficiario beneficiario, LocalDate fechaColecta) {
        LocalDate nacimiento = beneficiario.getFechaNacimiento();
        if (nacimiento == null) {
            return false;
        }
        try {
            return LocalDate.of(
                    fechaColecta.getYear(),
                    nacimiento.getMonthValue(),
                    nacimiento.getDayOfMonth()).equals(fechaColecta);
        } catch (DateTimeException e) {
            return nacimiento.getMonthValue() == 2
                    && nacimiento.getDayOfMonth() == 29
                    && fechaColecta.getMonthValue() == 3
                    && fechaColecta.getDayOfMonth() == 1
                    && !fechaColecta.isLeapYear();
        }
    }

    private record Ubicacion(String grupoId, String cicloId, String beneficiarioId) {
    }

    private record Resolucion(Ubicacion ubicacion, String motivo) {
        private static Resolucion aceptada(Ubicacion ubicacion) {
            return new Resolucion(ubicacion, null);
        }

        private static Resolucion rechazada(String motivo) {
            return new Resolucion(null, motivo);
        }
    }
}
