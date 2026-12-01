package com.colectaapp.backend.grupos;

import com.colectaapp.backend.auth.Rol;
import com.colectaapp.backend.colectas.CicloLectivoRepository;
import com.colectaapp.backend.indices.dto.IndicesDtos.*;
import com.colectaapp.backend.indices.votacion.VotacionIndice;
import com.colectaapp.backend.indices.votacion.VotacionIndiceRepository;
import com.colectaapp.backend.participantes.Beneficiario;
import com.colectaapp.backend.participantes.Participante;
import com.colectaapp.backend.participantes.ParticipanteRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;

import java.time.LocalDate;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@SpringBootTest(properties = {
        "spring.mongodb.database=gestion_cumpleanos_multigrupos_test",
        "spring.data.mongodb.auto-index-creation=false"
})
@ActiveProfiles("verificar-mongo")
class CreacionGrupoServiceIntegrationTest {

    @Autowired
    private CreacionGrupoService service;

    @Autowired
    private GrupoRepository grupoRepository;

    @Autowired
    private MembresiaGrupoRepository membresiaRepository;

    @Autowired
    private CicloLectivoRepository cicloRepository;

    @Autowired
    private VotacionIndiceRepository votacionRepository;

    @Autowired
    private ParticipanteRepository participanteRepository;

    @Autowired
    private InvitacionGrupoService invitacionService;

    @MockitoSpyBean
    private InvitacionGrupoRepository invitacionRepository;

    @Autowired
    private MongoTemplate mongoTemplate;

    private String participanteId;
    private String hijoId;

    private final LocalDate fechaInicio =
            LocalDate.of(2026, 3, 1);

    @BeforeEach
    void preparar() {

        assertEquals(
                "gestion_cumpleanos_multigrupos_test",
                mongoTemplate.getDb().getName(),
                "Las pruebas solo pueden ejecutarse en la base de pruebas.");

        hijoId = UUID.randomUUID().toString();

        Beneficiario hijo = new Beneficiario(
                "Beneficiario de prueba",
                LocalDate.of(2018, 5, 15));

        hijo.setId(hijoId);

        Participante participante = new Participante();
        participante.setNombre("Integracion");
        participante.setApellido("Temporal");
        participante.setEmail(
                "integracion-" + UUID.randomUUID() + "@test.com");
        participante.setActivo(true);
        participante.setRol(Rol.PARTICIPANTE);
        participante.setHijos(
                new ArrayList<>(List.of(hijo)));

        participanteId = participanteRepository
                .save(participante)
                .getId();
    }

    private NuevaVotacionRequest opcionesValidas() {

        return new NuevaVotacionRequest(List.of(
                new OpcionRequest("nafta_ypf", 5.0),
                new OpcionRequest("dolar_mep", 5.0),
                new OpcionRequest("cajita_feliz", 1.0)));
    }

    private CreacionGrupoService.CreacionGrupoResponse crearGrupo(
            String nombre,
            NuevaVotacionRequest opciones) {

        return service.crearGrupoCompleto(
                nombre,
                participanteId,
                fechaInicio,
                List.of(hijoId),
                opciones);
    }

    // 1. Persistencia completa, incluida la invitación.
    @Test
    void guardaGrupoMembresiaCicloVotacionEInvitacion() {

        var respuesta = crearGrupo(
                "Integracion-" + UUID.randomUUID(),
                opcionesValidas());

        String grupoId = respuesta.grupo().getId();
        String cicloId = respuesta.ciclo().getId();

        assertTrue(grupoRepository.findById(grupoId).isPresent());

        var membresia = membresiaRepository
                .findByGrupoIdAndParticipanteId(
                        grupoId, participanteId)
                .orElseThrow();

        assertEquals(Rol.ADMINISTRADOR, membresia.getRol());
        assertEquals(List.of(hijoId), membresia.getHijosIds());

        var ciclo = cicloRepository.findById(cicloId)
                .orElseThrow();

        assertEquals(grupoId, ciclo.getGrupoId());
        assertEquals(fechaInicio, ciclo.getFechaInicio());

        assertEquals(
                LocalDate.of(2027, 2, 28),
                ciclo.getFechaFin());

        var votacion = votacionRepository
                .findByGrupoIdAndCicloLectivoId(
                        grupoId, cicloId)
                .orElseThrow();

        assertEquals(VotacionIndice.ABIERTA, votacion.getEstado());
        assertEquals(3, votacion.getOpciones().size());
        assertNotNull(votacion.getFechaVencimiento());

        // Comprobar la invitación generada automáticamente.
        assertNotNull(respuesta.invitacion());

        assertEquals(
                grupoId,
                respuesta.invitacion().grupoId());

        assertNotNull(respuesta.invitacion().codigo());

        assertEquals(
                22,
                respuesta.invitacion().codigo().length());

        var invitaciones = invitacionRepository
                .findByGrupoId(grupoId);

        assertEquals(1, invitaciones.size());

        InvitacionGrupo invitacion = invitaciones.getFirst();

        assertTrue(invitacion.isActiva());

        assertEquals(
                participanteId,
                invitacion.getCreadaPor());

        assertNotEquals(
                respuesta.invitacion().codigo(),
                invitacion.getCodigoHash());

        assertEquals(
                64,
                invitacion.getCodigoHash().length());

        assertTrue(
                invitacion.getFechaExpiracion()
                        .isAfter(Instant.now()));

        var validada = invitacionService.validarCodigo(
                respuesta.invitacion().codigo());

        assertEquals(
                invitacion.getId(),
                validada.getId());
    }

    // 2. Rollback completo si falla la votación.
    @Test
    void revierteTodoSiFallaVotacion() {

        String nombreGrupo =
                "Rollback-Completo-" + UUID.randomUUID();

        var opcionesInvalidas = new NuevaVotacionRequest(List.of(
                new OpcionRequest("nafta_ypf", -5.0),
                new OpcionRequest("dolar_mep", 5.0),
                new OpcionRequest("cajita_feliz", 1.0)));

        long gruposAntes = grupoRepository.count();
        long membresiasAntes = membresiaRepository.count();
        long ciclosAntes = cicloRepository.count();
        long votacionesAntes = votacionRepository.count();
        long invitacionesAntes = invitacionRepository.count();

        var error = assertThrows(
                ResponseStatusException.class,
                () -> crearGrupo(nombreGrupo, opcionesInvalidas));

        assertEquals(
                HttpStatus.BAD_REQUEST,
                error.getStatusCode());

        assertFalse(grupoRepository
                .existsByNombreIgnoreCaseAndActivoTrue(nombreGrupo));

        assertTrue(membresiaRepository
                .findByParticipanteIdAndActivoTrue(participanteId)
                .isEmpty());

        assertEquals(gruposAntes, grupoRepository.count());
        assertEquals(membresiasAntes, membresiaRepository.count());
        assertEquals(ciclosAntes, cicloRepository.count());
        assertEquals(votacionesAntes, votacionRepository.count());
        assertEquals(invitacionesAntes, invitacionRepository.count());
    }

    // 3. Dos grupos independientes durante el mismo año.
    @Test
    void permiteDosGruposConVotacionesDelMismoAnio() {

        var primero = crearGrupo(
                "Grupo-A-" + UUID.randomUUID(),
                opcionesValidas());

        var segundo = crearGrupo(
                "Grupo-B-" + UUID.randomUUID(),
                opcionesValidas());

        assertNotEquals(
                primero.grupo().getId(),
                segundo.grupo().getId());

        assertNotEquals(
                primero.ciclo().getId(),
                segundo.ciclo().getId());

        assertNotEquals(
                primero.votacion().id(),
                segundo.votacion().id());

        assertEquals(
                primero.ciclo().getAnio(),
                segundo.ciclo().getAnio());

        assertTrue(votacionRepository
                .findByGrupoIdAndCicloLectivoId(
                        primero.grupo().getId(),
                        primero.ciclo().getId())
                .isPresent());

        assertTrue(votacionRepository
                .findByGrupoIdAndCicloLectivoId(
                        segundo.grupo().getId(),
                        segundo.ciclo().getId())
                .isPresent());

        assertEquals(2, membresiaRepository
                .findByParticipanteIdAndActivoTrue(participanteId)
                .size());

        // Cada grupo tiene su propio código.
        assertNotEquals(
                primero.invitacion().codigo(),
                segundo.invitacion().codigo());

        var invitacionPrimera = invitacionService.validarCodigo(
                primero.invitacion().codigo());

        var invitacionSegunda = invitacionService.validarCodigo(
                segundo.invitacion().codigo());

        assertEquals(
                primero.grupo().getId(),
                invitacionPrimera.getGrupoId());

        assertEquals(
                segundo.grupo().getId(),
                invitacionSegunda.getGrupoId());

        assertEquals(1, invitacionRepository
                .findByGrupoId(primero.grupo().getId())
                .size());

        assertEquals(1, invitacionRepository
                .findByGrupoId(segundo.grupo().getId())
                .size());
    }

    // 4. Rollback completo si falla la invitación.
    @Test
    void revierteTodoSiFallaInvitacion() {

        String nombreGrupo =
                "Rollback-Invitacion-" + UUID.randomUUID();

        long gruposAntes = grupoRepository.count();
        long membresiasAntes = membresiaRepository.count();
        long ciclosAntes = cicloRepository.count();
        long votacionesAntes = votacionRepository.count();
        long invitacionesAntes = invitacionRepository.count();

        doThrow(new IllegalStateException(
                "Fallo simulado al guardar la invitación"))
                .when(invitacionRepository)
                .save(any(InvitacionGrupo.class));

        try {

            var error = assertThrows(
                    IllegalStateException.class,
                    () -> crearGrupo(
                            nombreGrupo,
                            opcionesValidas()));

            assertEquals(
                    "Fallo simulado al guardar la invitación",
                    error.getMessage());

            verify(invitacionRepository)
                    .save(any(InvitacionGrupo.class));

        } finally {

            reset(invitacionRepository);
        }

        assertFalse(grupoRepository
                .existsByNombreIgnoreCaseAndActivoTrue(nombreGrupo));

        assertTrue(membresiaRepository
                .findByParticipanteIdAndActivoTrue(participanteId)
                .isEmpty());

        assertEquals(gruposAntes, grupoRepository.count());
        assertEquals(membresiasAntes, membresiaRepository.count());
        assertEquals(ciclosAntes, cicloRepository.count());
        assertEquals(votacionesAntes, votacionRepository.count());
        assertEquals(invitacionesAntes, invitacionRepository.count());
    }

    // Eliminar únicamente los datos creados por estas pruebas.
    @AfterEach
    void limpiar() {

        if (participanteId == null) {
            return;
        }

        assertEquals(
                "gestion_cumpleanos_multigrupos_test",
                mongoTemplate.getDb().getName());

        List<Grupo> grupos = mongoTemplate.find(
                Query.query(
                        Criteria.where("creadoPor").is(participanteId)),
                Grupo.class);

        for (Grupo grupo : grupos) {

            String grupoId = grupo.getId();

            mongoTemplate.remove(
                    Query.query(
                            Criteria.where("grupoId").is(grupoId)),
                    InvitacionGrupo.class);

            mongoTemplate.remove(
                    Query.query(
                            Criteria.where("grupoId").is(grupoId)),
                    VotacionIndice.class);

            mongoTemplate.remove(
                    Query.query(
                            Criteria.where("grupoId").is(grupoId)),
                    "ciclos_lectivos");

            mongoTemplate.remove(
                    Query.query(
                            Criteria.where("grupoId").is(grupoId)),
                    MembresiaGrupo.class);

            grupoRepository.deleteById(grupoId);
        }

        participanteRepository.deleteById(participanteId);
    }
}