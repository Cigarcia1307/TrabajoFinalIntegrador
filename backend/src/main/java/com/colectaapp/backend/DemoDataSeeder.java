package com.colectaapp.backend;

import com.colectaapp.backend.aportes.Aporte;
import com.colectaapp.backend.auth.Rol;
import com.colectaapp.backend.colectas.CicloLectivo;
import com.colectaapp.backend.colectas.CicloLectivoRepository;
import com.colectaapp.backend.colectas.Colecta;
import com.colectaapp.backend.colectas.ColectaRepository;
import com.colectaapp.backend.colectas.ColectaService;
import com.colectaapp.backend.colectas.PostulacionVoluntario;
import com.colectaapp.backend.colectas.PostulacionVoluntarioRepository;
import com.colectaapp.backend.congelamiento.PrecioReferencia;
import com.colectaapp.backend.congelamiento.PrecioReferenciaRepository;
import com.colectaapp.backend.indices.cotizaciones.CotizacionCargada;
import com.colectaapp.backend.indices.cotizaciones.CotizacionCargadaRepository;
import com.colectaapp.backend.indices.votacion.VotacionIndice;
import com.colectaapp.backend.indices.votacion.VotacionIndiceRepository;
import com.colectaapp.backend.participantes.Beneficiario;
import com.colectaapp.backend.participantes.Participante;
import com.colectaapp.backend.participantes.ParticipanteRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Datos de demostración: 6 familias, la rueda del año con colectas en distintos estados,
 * la votación cerrada y precios cargados. Se vuelven a escribir en cada arranque.
 *
 * Con el perfil "desde-cero" no se cargan: la app arranca vacía (ver InicioDesdeCero).
 */
@Component
@Profile("!desde-cero")
public class DemoDataSeeder implements CommandLineRunner {

    /**
     * Fechas de la demo relativas a hoy: así, el día que se mire, siempre hay tres colectas
     * cerradas, una cobrándose con el plazo de pago vencido y dos por venir.
     * Días desde "hoy" hasta cada cumple (en el orden de la rueda).
     */
    private static final Map<String, Integer> DIAS_HASTA_EL_CUMPLE = Map.of(
            "Tomás", -150,
            "Sofía", -95,
            "Valentina", -50,
            "Martina", -10,
            "Benjamín", 6,
            "Camila", 13);
    private static final int PRIMER_CUMPLE = -150;
    private static final int ULTIMO_CUMPLE = 13;
    /** Edad aproximada de los chicos de la demo (un 5.º/6.º grado). */
    private static final int EDAD = 11;

    private final LocalDate hoy = LocalDate.now();
    /**
     * El "hoy" de la demo. Toda la rueda tiene que caer dentro de un mismo año: si hoy está muy
     * cerca del principio o del fin del año, se corre lo justo para que entre.
     */
    private final LocalDate ancla = acotar(hoy);
    private final int CICLO = ancla.getYear();

    private static LocalDate acotar(LocalDate dia) {
        LocalDate minimo = LocalDate.of(dia.getYear(), 1, 1).minusDays(PRIMER_CUMPLE);
        LocalDate maximo = LocalDate.of(dia.getYear(), 12, 31).minusDays(ULTIMO_CUMPLE);
        if (dia.isBefore(minimo)) {
            return minimo;
        }
        return dia.isAfter(maximo) ? maximo : dia;
    }

    /** Fecha del cumple de cada chico en el ciclo de la demo. */
    private LocalDate cumple(String nombre) {
        return ancla.plusDays(DIAS_HASTA_EL_CUMPLE.get(nombre));
    }

    private LocalDate nacimiento(String nombre) {
        return cumple(nombre).minusYears(EDAD);
    }

    private final ParticipanteRepository participanteRepository;
    private final CicloLectivoRepository cicloRepository;
    private final ColectaRepository colectaRepository;
    private final ColectaService colectaService;
    private final PostulacionVoluntarioRepository postulacionRepository;
    private final VotacionIndiceRepository votacionRepository;
    private final CotizacionCargadaRepository cotizacionCargadaRepository;
    private final PrecioReferenciaRepository precioReferenciaRepository;
    private final PasswordEncoder passwordEncoder;

    public DemoDataSeeder(
            ParticipanteRepository participanteRepository,
            CicloLectivoRepository cicloRepository,
            ColectaRepository colectaRepository,
            ColectaService colectaService,
            PostulacionVoluntarioRepository postulacionRepository,
            VotacionIndiceRepository votacionRepository,
            CotizacionCargadaRepository cotizacionCargadaRepository,
            PrecioReferenciaRepository precioReferenciaRepository,
            PasswordEncoder passwordEncoder) {
        this.participanteRepository = participanteRepository;
        this.cicloRepository = cicloRepository;
        this.colectaRepository = colectaRepository;
        this.colectaService = colectaService;
        this.postulacionRepository = postulacionRepository;
        this.votacionRepository = votacionRepository;
        this.cotizacionCargadaRepository = cotizacionCargadaRepository;
        this.precioReferenciaRepository = precioReferenciaRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        Map<String, Participante> participantes = crearParticipantes();
        crearCicloYColectas(participantes);
        crearVoluntarios(participantes);
        crearVotacion(participantes.get("juan").getId());
        crearPrecios(participantes.get("juan").getEmail());
    }

    private Map<String, Participante> crearParticipantes() {
        Participante juan = guardarParticipante("6a9dec18b9068acfd506196b",
                "Juan", "Pérez", "juan.perez@gmail.com", "3511234567",
                "juan.perez.mp", Rol.ADMINISTRADOR,
                new Beneficiario("Tomás", nacimiento("Tomás")));

        Participante maria = guardarParticipante("6a9dfd0ab9068acfd5061971",
                "María", "Gómez", "maria.gomez@gmail.com", "3512345678",
                "maria.gomez.mp", Rol.PARTICIPANTE,
                new Beneficiario("Sofía", nacimiento("Sofía")));

        Participante carlos = guardarParticipante("6a9dfd4ab9068acfd5061973",
                "Carlos", "Fernández", "carlos.fernandez@gmail.com", "3513456789",
                "carlos.fernandez.mp", Rol.PARTICIPANTE,
                new Beneficiario("Valentina", nacimiento("Valentina")));

        Participante laura = guardarParticipante("6a9e10aab9068acfd5061975",
                "Laura", "Paz", "laura.paz@gmail.com", "3514567890",
                "laura.paz.mp", Rol.PARTICIPANTE,
                new Beneficiario("Martina", nacimiento("Martina")));

        Participante diego = guardarParticipante("6a9e10bbb9068acfd5061977",
                "Diego", "Ríos", "diego.rios@gmail.com", "3515678901",
                "diego.rios.mp", Rol.PARTICIPANTE,
                new Beneficiario("Benjamín", nacimiento("Benjamín")));

        Participante ana = guardarParticipante("6a9e10ccb9068acfd5061979",
                "Ana", "Suárez", "ana.suarez@gmail.com", "3516789012",
                "ana.suarez.mp", Rol.PARTICIPANTE,
                new Beneficiario("Camila", nacimiento("Camila")));

        return Map.of(
                "juan", juan,
                "maria", maria,
                "carlos", carlos,
                "laura", laura,
                "diego", diego,
                "ana", ana);
    }

    private Participante guardarParticipante(
            String id,
            String nombre,
            String apellido,
            String email,
            String telefono,
            String cbuAlias,
            Rol rol,
            Beneficiario hijo) {

        Participante participante = participanteRepository.findByEmail(email)
                .orElseGet(Participante::new);

        participante.setId(participante.getId() == null ? id : participante.getId());
        participante.setNombre(nombre);
        participante.setApellido(apellido);
        participante.setEmail(email);
        participante.setTelefono(telefono);
        participante.setCbuAlias(cbuAlias);
        participante.setRol(rol);
        participante.setActivo(true);
        participante.setHijos(new ArrayList<>(List.of(hijo)));

        String password = rol == Rol.ADMINISTRADOR ? "Admin123!" : "Participante123!";
        participante.setPassword(passwordEncoder.encode(password));

        return participanteRepository.save(participante);
    }

    private void crearCicloYColectas(Map<String, Participante> participantes) {
        CicloLectivo ciclo = cicloRepository.findByAnio(CICLO)
                .orElseGet(() -> cicloRepository.save(new CicloLectivo(null, CICLO, true)));
        // Un solo ciclo activo: si la demo pasó a otro año, el anterior queda cerrado.
        for (CicloLectivo otro : cicloRepository.findAll()) {
            boolean debeEstarActivo = otro.getId().equals(ciclo.getId());
            if (otro.isActivo() != debeEstarActivo) {
                otro.setActivo(debeEstarActivo);
                cicloRepository.save(otro);
            }
        }

        if (!colectaRepository.existsByCicloLectivo(CICLO)) {
            colectaService.generarColectas(CICLO, participantes.get("maria").getId());
        }

        configurarColectas(participantes);
    }

    private void configurarColectas(Map<String, Participante> participantes) {
        List<String> ids = participantes.values().stream()
                .map(Participante::getId)
                .toList();

        for (Colecta colecta : colectaRepository.findByCicloLectivo(CICLO)) {
            String padreBeneficiario = colecta.getPadreId();
            List<Aporte> aportes = new ArrayList<>();

            for (String padreId : ids) {
                if (!padreId.equals(padreBeneficiario)) {
                    aportes.add(Aporte.nuevo(padreId));
                }
            }

            String nombre = colecta.getBeneficiarioNombre();
            if (DIAS_HASTA_EL_CUMPLE.containsKey(nombre)) {
                colecta.setFechaCumpleanos(cumple(nombre));
            }

            if ("Tomás".equals(colecta.getBeneficiarioNombre())) {
                completarColecta(colecta, "cerrada", 5600, 28000, 1, 5600,
                        aportes, cumple("Tomás").minusDays(2));
            } else if ("Sofía".equals(colecta.getBeneficiarioNombre())) {
                for (Aporte aporte : aportes) {
                    if (aporte.getPadreId().equals(participantes.get("ana").getId())) {
                        aporte.setParticipa(false);
                    } else {
                    aporte.setParticipa(true);
                    aporte.setPagado(true);
                    aporte.setMontoPagado(6250);
                    aporte.setFechaPago(cumple("Sofía").minusDays(2).toString());
                    }
                }
                completarColecta(colecta, "cerrada", 6250, 31250, 1, 6250,
                        aportes, cumple("Sofía").minusDays(2));
            } else if ("Valentina".equals(colecta.getBeneficiarioNombre())) {
                // Rotación justa: le tocaba a María, que ya recaudó la primera como voluntaria.
                // Pasa a Ana (último cumple). Se fija acá para las bases armadas con la regla anterior.
                colecta.setRecaudadorId(participantes.get("ana").getId());
                completarColecta(colecta, "cerrada", 7100, 35500, 1, 7100,
                        aportes, cumple("Valentina").minusDays(3));
            } else if ("Martina".equals(colecta.getBeneficiarioNombre())) {
                for (Aporte aporte : aportes) {
                    if (aporte.getPadreId().equals(participantes.get("juan").getId())
                            || aporte.getPadreId().equals(participantes.get("carlos").getId())) {
                        aporte.setParticipa(true);
                        aporte.setPagado(true);
                        aporte.setMontoPagado(7450);
                        aporte.setFechaPago(cumple("Martina").minusDays(1).toString());
                    } else if (aporte.getPadreId().equals(participantes.get("maria").getId())) {
                        aporte.setParticipa(true);
                    } else if (aporte.getPadreId().equals(participantes.get("diego").getId())) {
                        aporte.setParticipa(false);
                    }
                }
                completarColecta(colecta, "en_recaudacion", 7450, 37250, 5, 7450,
                        aportes, null);
            } else if ("Benjamín".equals(colecta.getBeneficiarioNombre())) {
                completarColecta(colecta, "en_recaudacion", 0, 0, null, 0,
                        aportes, null);
            } else if ("Camila".equals(colecta.getBeneficiarioNombre())) {
                completarColecta(colecta, "en_recaudacion", 0, 0, null, 0,
                        aportes, null);
            }

            colectaRepository.save(colecta);
        }
    }

    private void completarColecta(
            Colecta colecta,
            String estado,
            double montoIndividual,
            double montoTotal,
            Integer cantidadUnidades,
            double montoPagado,
            List<Aporte> aportes,
            LocalDate fechaPagos) {

        colecta.setEstadoColecta(estado);
        colecta.setMontoIndividualPesos(montoIndividual);
        colecta.setMontoTotalObjetivo(montoTotal);
        colecta.setIndiceReferencia("nafta_ypf");
        colecta.setCantidadUnidades(cantidadUnidades == null ? null : cantidadUnidades.doubleValue());

        // Las cerradas de la demo se cerraron porque todos pagaron, unos días después de los pagos.
        colecta.setFechaCierre("cerrada".equals(estado) && fechaPagos != null ? fechaPagos.plusDays(5) : null);
        colecta.setMotivoCierre("cerrada".equals(estado) ? "todos_pagaron" : null);

        if ("cerrada".equals(estado)) {
            for (Aporte aporte : aportes) {
                if (aporte.getParticipa() == null) {
                    aporte.setParticipa(true);
                }
                if (Boolean.TRUE.equals(aporte.getParticipa())) {
                    aporte.setPagado(true);
                    aporte.setMontoPagado(montoPagado);
                    aporte.setFechaPago(fechaPagos == null ? null : fechaPagos.toString());
                }
            }
        }

        colecta.setAportes(aportes);
    }

    /**
     * María se postuló como titular (recauda el primer cumple) y Diego como suplente.
     * Solo si todavía no hay postulaciones: las que se hagan probando la app se respetan.
     */
    private void crearVoluntarios(Map<String, Participante> participantes) {
        if (!postulacionRepository.findByCicloLectivo(CICLO).isEmpty()) {
            return;
        }
        postulacionRepository.save(new PostulacionVoluntario(null, CICLO,
                participantes.get("maria").getId(), "TITULAR", cumple("Tomás").minusDays(30).atStartOfDay()));
        postulacionRepository.save(new PostulacionVoluntario(null, CICLO,
                participantes.get("diego").getId(), "SUPLENTE", cumple("Tomás").minusDays(29).atStartOfDay()));
    }

    private void crearVotacion(String adminId) {
        LocalDate apertura = cumple("Tomás").minusDays(18);
        var existente = votacionRepository.findByCicloLectivo(CICLO);
        if (existente.isPresent()) {
            // Se respeta lo que se votó, pero las fechas acompañan a la demo.
            VotacionIndice votacion = existente.get();
            votacion.setFechaApertura(apertura);
            votacion.setFechaCierre(apertura.plusDays(7));
            votacion.getVotos().forEach(v -> v.setFecha(apertura.plusDays(1)));
            votacionRepository.save(votacion);
            return;
        }

        VotacionIndice votacion = new VotacionIndice();
        votacion.setCicloLectivo(CICLO);
        votacion.setEstado(VotacionIndice.CERRADA);
        votacion.setCreadaPor(adminId);
        votacion.setFechaApertura(apertura);
        votacion.setFechaCierre(apertura.plusDays(7));
        votacion.setOpciones(List.of(
                new VotacionIndice.Opcion("nafta_ypf", 5),
                new VotacionIndice.Opcion("dolar_mep", 5),
                new VotacionIndice.Opcion("cajita_feliz", 1)));
        votacion.setVotos(List.of(
                new VotacionIndice.Voto("6a9dec18b9068acfd506196b", "nafta_ypf", apertura.plusDays(1)),
                new VotacionIndice.Voto("6a9dfd0ab9068acfd5061971", "nafta_ypf", apertura.plusDays(2)),
                new VotacionIndice.Voto("6a9dfd4ab9068acfd5061973", "dolar_mep", apertura.plusDays(3))));
        votacion.setIndiceElegido("nafta_ypf");
        votacion.setCantidadUnidades(5.0);
        votacionRepository.save(votacion);
    }

    /**
     * Precios cargados a mano por la organización, relativos a hoy:
     * - Cajita Feliz: hace 20 días (se carga siempre a mano).
     * - Nafta: hace 2 días, como respaldo de la fuente automática (que no responde).
     * Y el precio con que se congeló el monto de cada colecta cerrada y de la que se está cobrando.
     */
    private void crearPrecios(String adminEmail) {
        asegurarPrecioCargado("cajita_feliz", hoy.minusDays(20), 15200, adminEmail);
        asegurarPrecioCargado("nafta_ypf", hoy.minusDays(2), 1490, adminEmail);

        Map<String, Double> precioAlCongelar = Map.of(
                "Tomás", 1120.0, "Sofía", 1250.0, "Valentina", 1420.0, "Martina", 1490.0);
        precioReferenciaRepository.deleteAll();
        for (Colecta colecta : colectaRepository.findByCicloLectivo(CICLO)) {
            Double precio = precioAlCongelar.get(colecta.getBeneficiarioNombre());
            if (precio != null) {
                precioReferenciaRepository.save(new PrecioReferencia(
                        null, colecta.getId(), "nafta_ypf",
                        colecta.getFechaCumpleanos().minusDays(1), precio));
            }
        }
    }

    /** Guarda un precio cargado a mano si el último es más viejo que la fecha indicada. */
    private void asegurarPrecioCargado(String indice, LocalDate fecha, double valor, String adminEmail) {
        boolean alDia = cotizacionCargadaRepository.findFirstByIndiceOrderByFechaDesc(indice)
                .map(c -> !c.getFecha().isBefore(fecha))
                .orElse(false);
        if (!alDia) {
            cotizacionCargadaRepository.save(new CotizacionCargada(null, indice, fecha, valor, adminEmail));
        }
    }
}
