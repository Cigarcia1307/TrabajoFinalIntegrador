package com.colectaapp.backend;

import com.colectaapp.backend.aportes.Aporte;
import com.colectaapp.backend.auth.Rol;
import com.colectaapp.backend.colectas.CicloLectivo;
import com.colectaapp.backend.colectas.CicloLectivoRepository;
import com.colectaapp.backend.colectas.Colecta;
import com.colectaapp.backend.colectas.ColectaGrupoService;
import com.colectaapp.backend.colectas.ColectaRepository;
import com.colectaapp.backend.congelamiento.PrecioReferencia;
import com.colectaapp.backend.congelamiento.PrecioReferenciaRepository;
import com.colectaapp.backend.grupos.Grupo;
import com.colectaapp.backend.grupos.GrupoRepository;
import com.colectaapp.backend.grupos.MembresiaGrupo;
import com.colectaapp.backend.grupos.MembresiaGrupoRepository;
import com.colectaapp.backend.grupos.SolicitudGrupo;
import com.colectaapp.backend.grupos.SolicitudGrupoRepository;
import com.colectaapp.backend.indices.cotizaciones.CotizacionCargada;
import com.colectaapp.backend.indices.cotizaciones.CotizacionCargadaRepository;
import com.colectaapp.backend.indices.votacion.VotacionIndice;
import com.colectaapp.backend.indices.votacion.VotacionIndiceRepository;
import com.colectaapp.backend.participantes.Beneficiario;
import com.colectaapp.backend.participantes.Participante;
import com.colectaapp.backend.participantes.ParticipanteRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
@Profile("cargar-datos-demo")
public class DemoDataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DemoDataSeeder.class);
    private static final String BASE_PRUEBAS =
            "gestion_cumpleanos_multigrupos_test";
    private static final ZoneId ZONA_HORARIA =
            ZoneId.of("America/Argentina/Buenos_Aires");

    private static final String GRUPO_MANANA_ID = "6f0000000000000000000001";
    private static final String GRUPO_TARDE_ID = "6f0000000000000000000002";
    private static final String CICLO_MANANA_ID = "6f0000000000000000000003";
    private static final String CICLO_TARDE_ID = "6f0000000000000000000004";
    private static final String SOLICITUD_ID = "6f0000000000000000000005";

    private static final String LUCIA_ID = "6f0000000000000000000011";
    private static final String MARIA_ID = "6f0000000000000000000012";
    private static final String CARLOS_ID = "6f0000000000000000000013";
    private static final String LAURA_ID = "6f0000000000000000000014";
    private static final String DIEGO_ID = "6f0000000000000000000015";
    private static final String ANA_ID = "6f0000000000000000000016";

    private static final String HIJA_OLIVIA_ID =
            "d5000000-0000-4000-8000-000000000001";
    private static final String HIJO_MATEO_ID =
            "d5000000-0000-4000-8000-000000000002";
    private static final String HIJA_ALMA_ID =
            "d5000000-0000-4000-8000-000000000003";
    private static final String HIJO_JULIAN_ID =
            "d5000000-0000-4000-8000-000000000004";
    private static final String HIJA_VALENTINA_ID =
            "d5000000-0000-4000-8000-000000000005";
    private static final String HIJA_DELFINA_ID =
            "d5000000-0000-4000-8000-000000000006";
    private static final String HIJO_BENJAMIN_ID =
            "d5000000-0000-4000-8000-000000000007";

    private static final double PRECIO_NAFTA_DEMO = 1500;
    private static final double UNIDADES_DEMO = 5;

    private final MongoTemplate mongoTemplate;
    private final ParticipanteRepository participanteRepository;
    private final GrupoRepository grupoRepository;
    private final MembresiaGrupoRepository membresiaRepository;
    private final CicloLectivoRepository cicloRepository;
    private final VotacionIndiceRepository votacionRepository;
    private final ColectaRepository colectaRepository;
    private final ColectaGrupoService colectaGrupoService;
    private final CotizacionCargadaRepository cotizacionRepository;
    private final PrecioReferenciaRepository precioReferenciaRepository;
    private final SolicitudGrupoRepository solicitudRepository;
    private final PasswordEncoder passwordEncoder;
    private final String demoPassword;

    public DemoDataSeeder(
            MongoTemplate mongoTemplate,
            ParticipanteRepository participanteRepository,
            GrupoRepository grupoRepository,
            MembresiaGrupoRepository membresiaRepository,
            CicloLectivoRepository cicloRepository,
            VotacionIndiceRepository votacionRepository,
            ColectaRepository colectaRepository,
            ColectaGrupoService colectaGrupoService,
            CotizacionCargadaRepository cotizacionRepository,
            PrecioReferenciaRepository precioReferenciaRepository,
            SolicitudGrupoRepository solicitudRepository,
            PasswordEncoder passwordEncoder,
            @Value("${DEMO_PASSWORD:}") String demoPassword) {
        this.mongoTemplate = mongoTemplate;
        this.participanteRepository = participanteRepository;
        this.grupoRepository = grupoRepository;
        this.membresiaRepository = membresiaRepository;
        this.cicloRepository = cicloRepository;
        this.votacionRepository = votacionRepository;
        this.colectaRepository = colectaRepository;
        this.colectaGrupoService = colectaGrupoService;
        this.cotizacionRepository = cotizacionRepository;
        this.precioReferenciaRepository = precioReferenciaRepository;
        this.solicitudRepository = solicitudRepository;
        this.passwordEncoder = passwordEncoder;
        this.demoPassword = demoPassword;
    }

    @Override
    public void run(String... args) {
        String base = mongoTemplate.getDb().getName();
        if (!BASE_PRUEBAS.equals(base)) {
            throw new IllegalStateException(
                    "Los datos de demostración solo se cargan en la base aislada de pruebas.");
        }
        if (demoPassword == null || demoPassword.isBlank()) {
            throw new IllegalStateException(
                    "Definí DEMO_PASSWORD localmente para habilitar las cuentas de demostración.");
        }

        LocalDate hoy = LocalDate.now(ZONA_HORARIA);
        List<PersonaDemo> personas = crearPersonas(hoy);
        Map<String, Participante> participantes = guardarParticipantes(personas);

        guardarGrupo(GRUPO_MANANA_ID, "Familias UTN - Turno Mañana",
                participantes.get("lucia").getId());
        guardarGrupo(GRUPO_TARDE_ID, "Familias UTN - Turno Tarde",
                participantes.get("maria").getId());
        guardarMembresias(personas, participantes);

        LocalDate inicioCiclo = hoy.minusMonths(6);
        LocalDate finCiclo = inicioCiclo.plusYears(1).minusDays(1);
        guardarCiclo(CICLO_MANANA_ID, GRUPO_MANANA_ID, inicioCiclo, finCiclo);
        guardarCiclo(CICLO_TARDE_ID, GRUPO_TARDE_ID, inicioCiclo, finCiclo);
        guardarVotacionCerrada(participantes, inicioCiclo.getYear(), hoy);
        guardarVotacionAbierta(participantes, inicioCiclo.getYear(), hoy);

        guardarCotizaciones(hoy, participantes.get("lucia").getEmail());
        List<Colecta> colectas = colectaGrupoService.generarOSincronizar(
                GRUPO_MANANA_ID, CICLO_MANANA_ID);
        configurarColectas(colectas, participantes, hoy);
        guardarSolicitudPendiente(participantes, hoy);
        log.info("Datos de demostración cargados en la base de pruebas: "
                + "2 grupos, 6 cuentas y {} colectas.", colectas.size());
    }

    private List<PersonaDemo> crearPersonas(LocalDate hoy) {
        return List.of(
                new PersonaDemo("lucia", LUCIA_ID, "Lucía", "Torres",
                        "demo.lucia@example.org", "3511000001", "lucia.demo",
                        List.of(hijo(HIJA_ALMA_ID, "Alma",
                                hoy.minusDays(100).minusYears(10)))),
                new PersonaDemo("maria", MARIA_ID, "María", "Gómez",
                        "demo.maria@example.org", "3511000002", "maria.demo",
                        List.of(
                                hijo(HIJA_OLIVIA_ID, "Olivia",
                                        hoy.minusDays(140).minusYears(10)),
                                hijo(HIJO_MATEO_ID, "Mateo",
                                        hoy.minusDays(139).minusYears(10)))),
                new PersonaDemo("carlos", CARLOS_ID, "Carlos", "Fernández",
                        "demo.carlos@example.org", "3511000003", "carlos.demo",
                        List.of(hijo(HIJO_JULIAN_ID, "Julián",
                                hoy.minusDays(60).minusYears(10)))),
                new PersonaDemo("laura", LAURA_ID, "Laura", "Paz",
                        "demo.laura@example.org", "3511000004", "laura.demo",
                        List.of(hijo(HIJA_VALENTINA_ID, "Valentina",
                                hoy.minusDays(20).minusYears(10)))),
                new PersonaDemo("diego", DIEGO_ID, "Diego", "Ríos",
                        "demo.diego@example.org", "3511000005", "diego.demo",
                        List.of(hijo(HIJA_DELFINA_ID, "Delfina",
                                hoy.plusDays(8).minusYears(10)))),
                new PersonaDemo("ana", ANA_ID, "Ana", "Suárez",
                        "demo.ana@example.org", "3511000006", "ana.demo",
                        List.of(hijo(HIJO_BENJAMIN_ID, "Benjamín",
                                hoy.plusDays(20).minusYears(10)))));
    }

    private Beneficiario hijo(String id, String nombre, LocalDate fechaNacimiento) {
        return new Beneficiario(id, nombre, fechaNacimiento, null);
    }

    private Map<String, Participante> guardarParticipantes(
            List<PersonaDemo> personas) {
        Map<String, Participante> resultado = new HashMap<>();
        for (PersonaDemo persona : personas) {
            Participante participante = participanteRepository
                    .findByEmail(persona.email())
                    .orElseGet(Participante::new);
            if (participante.getId() == null) {
                participante.setId(persona.id());
            }
            participante.setNombre(persona.nombre());
            participante.setApellido(persona.apellido());
            participante.setEmail(persona.email());
            participante.setTelefono(persona.telefono());
            participante.setCbuAlias(persona.alias());
            participante.setPassword(passwordEncoder.encode(demoPassword));
            participante.setRol(Rol.PARTICIPANTE);
            participante.setActivo(true);
            participante.setAccesoLegado(false);
            participante.setHijos(new ArrayList<>(persona.hijos()));
            resultado.put(persona.clave(), participanteRepository.save(participante));
        }
        return resultado;
    }

    private void guardarGrupo(String id, String nombre, String creadorId) {
        Grupo grupo = grupoRepository.findById(id).orElseGet(Grupo::new);
        grupo.setId(id);
        grupo.setNombre(nombre);
        grupo.setCreadoPor(creadorId);
        grupo.setActivo(true);
        grupoRepository.save(grupo);
    }

    private void guardarMembresias(
            List<PersonaDemo> personas,
            Map<String, Participante> participantes) {
        Map<String, List<String>> hijosPorClave = new HashMap<>();
        personas.forEach(persona -> hijosPorClave.put(
                persona.clave(),
                persona.hijos().stream().map(Beneficiario::getId).toList()));

        List<MembresiaDemo> membresias = List.of(
                new MembresiaDemo(GRUPO_MANANA_ID, "lucia",
                        Rol.ADMINISTRADOR, hijosPorClave.get("lucia")),
                new MembresiaDemo(GRUPO_MANANA_ID, "maria",
                        Rol.PARTICIPANTE, hijosPorClave.get("maria")),
                new MembresiaDemo(GRUPO_MANANA_ID, "carlos",
                        Rol.PARTICIPANTE, hijosPorClave.get("carlos")),
                new MembresiaDemo(GRUPO_MANANA_ID, "laura",
                        Rol.PARTICIPANTE, hijosPorClave.get("laura")),
                new MembresiaDemo(GRUPO_MANANA_ID, "diego",
                        Rol.PARTICIPANTE, hijosPorClave.get("diego")),
                new MembresiaDemo(GRUPO_MANANA_ID, "ana",
                        Rol.PARTICIPANTE, hijosPorClave.get("ana")),
                new MembresiaDemo(GRUPO_TARDE_ID, "lucia",
                        Rol.PARTICIPANTE, hijosPorClave.get("lucia")),
                new MembresiaDemo(GRUPO_TARDE_ID, "maria",
                        Rol.ADMINISTRADOR, List.of(HIJA_OLIVIA_ID)),
                new MembresiaDemo(GRUPO_TARDE_ID, "carlos",
                        Rol.PARTICIPANTE, hijosPorClave.get("carlos")),
                new MembresiaDemo(GRUPO_TARDE_ID, "diego",
                        Rol.PARTICIPANTE, hijosPorClave.get("diego")));

        for (MembresiaDemo spec : membresias) {
            String participanteId = participantes.get(spec.clave()).getId();
            MembresiaGrupo membresia = membresiaRepository
                    .findByGrupoIdAndParticipanteId(spec.grupoId(), participanteId)
                    .orElseGet(MembresiaGrupo::new);
            membresia.setGrupoId(spec.grupoId());
            membresia.setParticipanteId(participanteId);
            membresia.setRol(spec.rol());
            membresia.setActivo(true);
            membresia.setHijosIds(new ArrayList<>(spec.hijosIds()));
            membresiaRepository.save(membresia);
        }
    }

    private void guardarCiclo(
            String id, String grupoId, LocalDate inicio, LocalDate fin) {
        CicloLectivo ciclo = cicloRepository.findById(id).orElseGet(CicloLectivo::new);
        ciclo.setId(id);
        ciclo.setGrupoId(grupoId);
        ciclo.setFechaInicio(inicio);
        ciclo.setFechaFin(fin);
        ciclo.setAnio(inicio.getYear());
        ciclo.setActivo(true);
        cicloRepository.save(ciclo);
    }

    private void guardarVotacionCerrada(
            Map<String, Participante> participantes, int anio, LocalDate hoy) {
        List<VotacionIndice.Voto> votos = List.of(
                voto(participantes.get("lucia"), "nafta_ypf", hoy.minusDays(16)),
                voto(participantes.get("maria"), "nafta_ypf", hoy.minusDays(15)),
                voto(participantes.get("carlos"), "nafta_ypf", hoy.minusDays(14)),
                voto(participantes.get("laura"), "dolar_mep", hoy.minusDays(13)));
        guardarVotacion(GRUPO_MANANA_ID, CICLO_MANANA_ID,
                participantes.get("lucia").getId(), anio,
                VotacionIndice.CERRADA, hoy.minusDays(17),
                hoy.minusDays(7).atStartOfDay(ZONA_HORARIA).toInstant(),
                hoy.minusDays(7), "nafta_ypf", UNIDADES_DEMO, votos);
    }

    private void guardarVotacionAbierta(
            Map<String, Participante> participantes, int anio, LocalDate hoy) {
        List<VotacionIndice.Voto> votos = List.of(
                voto(participantes.get("maria"), "dolar_mep", hoy),
                voto(participantes.get("carlos"), "nafta_ypf", hoy));
        guardarVotacion(GRUPO_TARDE_ID, CICLO_TARDE_ID,
                participantes.get("maria").getId(), anio,
                VotacionIndice.ABIERTA, hoy,
                Instant.now().plus(10, ChronoUnit.DAYS),
                null, null, null, votos);
    }

    private VotacionIndice.Voto voto(
            Participante participante, String indice, LocalDate fecha) {
        return new VotacionIndice.Voto(participante.getId(), indice, fecha);
    }

    private void guardarVotacion(
            String grupoId,
            String cicloId,
            String administradorId,
            int anio,
            String estado,
            LocalDate apertura,
            Instant vencimiento,
            LocalDate cierre,
            String indiceElegido,
            Double unidades,
            List<VotacionIndice.Voto> votos) {
        VotacionIndice votacion = votacionRepository
                .findByGrupoIdAndCicloLectivoId(grupoId, cicloId)
                .orElseGet(VotacionIndice::new);
        if (votacion.getId() == null) {
            votacion.setId(grupoId.equals(GRUPO_MANANA_ID)
                    ? "6f0000000000000000000021"
                    : "6f0000000000000000000022");
        }
        votacion.setGrupoId(grupoId);
        votacion.setCicloLectivoId(cicloId);
        votacion.setCicloLectivo(anio);
        votacion.setCreadaPor(administradorId);
        votacion.setEstado(estado);
        votacion.setFechaApertura(apertura);
        votacion.setFechaVencimiento(vencimiento);
        votacion.setFechaCierre(cierre);
        votacion.setOpciones(List.of(
                new VotacionIndice.Opcion("nafta_ypf", 5),
                new VotacionIndice.Opcion("dolar_mep", 4),
                new VotacionIndice.Opcion("cajita_feliz", 1)));
        votacion.setVotos(new ArrayList<>(votos));
        votacion.setIndiceElegido(indiceElegido);
        votacion.setCantidadUnidades(unidades);
        votacionRepository.save(votacion);
    }

    private void guardarCotizaciones(LocalDate hoy, String cargadaPor) {
        guardarCotizacion("nafta_ypf", hoy, PRECIO_NAFTA_DEMO, cargadaPor);
        guardarCotizacion("dolar_mep", hoy, 1350, cargadaPor);
        guardarCotizacion("cajita_feliz", hoy, 18000, cargadaPor);
    }

    private void guardarCotizacion(
            String indice, LocalDate fecha, double valor, String cargadaPor) {
        CotizacionCargada cotizacion = cotizacionRepository
                .findFirstByIndiceAndFecha(indice, fecha)
                .orElseGet(CotizacionCargada::new);
        cotizacion.setIndice(indice);
        cotizacion.setFecha(fecha);
        cotizacion.setValorUnitarioArs(valor);
        cotizacion.setCargadaPor(cargadaPor);
        cotizacionRepository.save(cotizacion);
    }

    private void configurarColectas(
            List<Colecta> colectas,
            Map<String, Participante> participantes,
            LocalDate hoy) {
        List<Participante> familias = List.of(
                participantes.get("lucia"),
                participantes.get("maria"),
                participantes.get("carlos"),
                participantes.get("laura"),
                participantes.get("diego"),
                participantes.get("ana"));
        List<Colecta> ordenadas = colectas.stream()
                .sorted(Comparator.comparingInt(Colecta::getOrdenEnLaRueda))
                .toList();
        if (ordenadas.size() < 7) {
            throw new IllegalStateException(
                    "No se generó la rueda demo completa; revisá los hijos asociados al grupo.");
        }

        for (Colecta colecta : ordenadas) {
            int posicion = colecta.getOrdenEnLaRueda() - 1;
            boolean cerrada = posicion < 4;
            boolean congelada = posicion < 5;
            colecta.setActivo(true);
            colecta.setEstadoColecta(cerrada ? "cerrada" : "en_recaudacion");
            colecta.setIndiceReferencia("nafta_ypf");
            colecta.setCantidadUnidades(congelada ? UNIDADES_DEMO : null);
            colecta.setPrecioReferencia(congelada ? PRECIO_NAFTA_DEMO : null);
            colecta.setMontoIndividualPesos(
                    congelada ? UNIDADES_DEMO * PRECIO_NAFTA_DEMO : 0);
            colecta.setMontoTotalObjetivo(
                    congelada
                            ? UNIDADES_DEMO * PRECIO_NAFTA_DEMO * (familias.size() - 1)
                            : 0);
            colecta.setAportes(crearAportes(
                    colecta, familias, posicion, hoy));
            Colecta guardada = colectaRepository.save(colecta);
            if (congelada) {
                guardarPrecioReferencia(guardada);
            }
        }
    }

    private List<Aporte> crearAportes(
            Colecta colecta,
            List<Participante> familias,
            int posicion,
            LocalDate hoy) {
        List<Aporte> aportes = new ArrayList<>();
        int numeroAportante = 0;
        for (Participante familia : familias) {
            if (familia.getId().equals(colecta.getPadreId())) {
                continue;
            }
            Aporte aporte = Aporte.nuevo(familia.getId());
            configurarAporte(aporte, posicion, numeroAportante, hoy);
            aportes.add(aporte);
            numeroAportante++;
        }
        return aportes;
    }

    private void configurarAporte(
            Aporte aporte, int posicion, int numeroAportante, LocalDate hoy) {
        boolean participa;
        boolean pagado = false;
        if (posicion < 4) {
            participa = true;
            pagado = posicion != 1 || numeroAportante < 4;
        } else if (posicion == 4) {
            participa = numeroAportante != 1 && numeroAportante != 3;
            pagado = numeroAportante == 0;
        } else if (posicion == 5) {
            participa = numeroAportante != 2 && numeroAportante != 4;
            pagado = numeroAportante == 0;
        } else {
            participa = numeroAportante != 0 && numeroAportante != 1;
        }
        aporte.setParticipa(participa);
        aporte.setPagado(participa && pagado);
        if (aporte.isPagado()) {
            aporte.setMontoPagado(UNIDADES_DEMO * PRECIO_NAFTA_DEMO);
            aporte.setFechaPago(hoy.minusDays(2).toString());
        }
    }

    private void guardarPrecioReferencia(Colecta colecta) {
        LocalDate fechaReferencia = colecta.getFechaCumpleanos().minusDays(1);
        PrecioReferencia referencia = precioReferenciaRepository
                .findByColectaId(colecta.getId())
                .orElseGet(PrecioReferencia::new);
        referencia.setColectaId(colecta.getId());
        referencia.setIndice("nafta_ypf");
        referencia.setFecha(fechaReferencia);
        referencia.setValorUnitarioArs(PRECIO_NAFTA_DEMO);
        referencia.setFechaCongelamientoPrevista(fechaReferencia);
        referencia.setFechaCongelamientoReal(fechaReferencia);
        precioReferenciaRepository.save(referencia);
    }

    private void guardarSolicitudPendiente(
            Map<String, Participante> participantes, LocalDate hoy) {
        SolicitudGrupo solicitud = solicitudRepository.findById(SOLICITUD_ID)
                .orElseGet(SolicitudGrupo::new);
        solicitud.setId(SOLICITUD_ID);
        solicitud.setGrupoId(GRUPO_MANANA_ID);
        solicitud.setParticipanteId(participantes.get("maria").getId());
        solicitud.setTipo(SolicitudGrupo.CAMBIO_HIJOS);
        solicitud.setHijosIds(List.of(HIJA_OLIVIA_ID));
        solicitud.setEstado(SolicitudGrupo.PENDIENTE);
        solicitud.setFechaSolicitud(hoy.minusDays(2).atStartOfDay(ZONA_HORARIA).toInstant());
        solicitudRepository.save(solicitud);
    }

    private record PersonaDemo(
            String clave,
            String id,
            String nombre,
            String apellido,
            String email,
            String telefono,
            String alias,
            List<Beneficiario> hijos) {
    }

    private record MembresiaDemo(
            String grupoId,
            String clave,
            Rol rol,
            List<String> hijosIds) {
    }
}
