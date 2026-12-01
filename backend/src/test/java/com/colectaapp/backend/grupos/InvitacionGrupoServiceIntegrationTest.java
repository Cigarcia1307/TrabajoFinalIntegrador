package com.colectaapp.backend.grupos;

import com.colectaapp.backend.auth.Rol;
import com.colectaapp.backend.participantes.Participante;
import com.colectaapp.backend.participantes.ParticipanteRepository;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@SpringBootTest(properties = {
        "spring.mongodb.database=gestion_cumpleanos_multigrupos_test",
        "spring.data.mongodb.auto-index-creation=false"
})
@ActiveProfiles("verificar-mongo")
class InvitacionGrupoServiceIntegrationTest {

    @Autowired
    private InvitacionGrupoService service;

    @MockitoSpyBean
    private InvitacionGrupoRepository invitacionRepository;

    @Autowired
    private GrupoRepository grupoRepository;

    @Autowired
    private MembresiaGrupoRepository membresiaRepository;

    @Autowired
    private ParticipanteRepository participanteRepository;

    @Autowired
    private MongoTemplate mongoTemplate;

    private String grupoId;
    private String participanteId;

    @BeforeEach
    void preparar() {

        assertEquals(
                "gestion_cumpleanos_multigrupos_test",
                mongoTemplate.getDb().getName());

        Participante participante = new Participante();

        participante.setNombre("Administrador");
        participante.setApellido("Temporal");
        participante.setEmail(
                "invitacion-" + UUID.randomUUID() + "@test.com");
        participante.setActivo(true);
        participante.setRol(Rol.PARTICIPANTE);

        participanteId = participanteRepository
                .save(participante)
                .getId();

        Grupo grupo = new Grupo();

        grupo.setNombre(
                "Invitacion-Test-" + UUID.randomUUID());
        grupo.setCreadoPor(participanteId);
        grupo.setActivo(true);

        grupoId = grupoRepository.save(grupo).getId();

        MembresiaGrupo membresia = new MembresiaGrupo();

        membresia.setGrupoId(grupoId);
        membresia.setParticipanteId(participanteId);
        membresia.setRol(Rol.ADMINISTRADOR);
        membresia.setActivo(true);

        membresiaRepository.save(membresia);
    }

    // 1. Generación y almacenamiento real.
    @Test
    void generaYGuardaInvitacion() {

        var respuesta = service.generarInvitacion(
                grupoId, participanteId);

        var invitaciones = invitacionRepository
                .findByGrupoId(grupoId);

        assertEquals(1, invitaciones.size());

        InvitacionGrupo guardada = invitaciones.getFirst();

        assertEquals(grupoId, guardada.getGrupoId());
        assertEquals(participanteId, guardada.getCreadaPor());
        assertTrue(guardada.isActiva());

        assertNotEquals(
                respuesta.codigo(),
                guardada.getCodigoHash());

        assertEquals(64, guardada.getCodigoHash().length());

        assertTrue(
                guardada.getFechaExpiracion()
                        .isAfter(Instant.now()));

        assertEquals(
                guardada.getId(),
                service.validarCodigo(respuesta.codigo()).getId());
    }

    // 2. El código puede reutilizarse.
    @Test
    void permiteReutilizarCodigo() {

        var respuesta = service.generarInvitacion(
                grupoId, participanteId);

        var primera = service.validarCodigo(
                respuesta.codigo());

        var segunda = service.validarCodigo(
                respuesta.codigo());

        assertEquals(primera.getId(), segunda.getId());
        assertTrue(segunda.isActiva());

        assertEquals(1, invitacionRepository
                .findByGrupoId(grupoId).size());
    }

    // 3. Regeneración e invalidación.
    @Test
    void regeneraEInvalidaCodigoAnterior() {

        var anterior = service.generarInvitacion(
                grupoId, participanteId);

        var nueva = service.regenerarInvitacion(
                grupoId, participanteId);

        assertNotEquals(anterior.codigo(), nueva.codigo());

        var error = assertThrows(
                ResponseStatusException.class,
                () -> service.validarCodigo(anterior.codigo()));

        assertEquals(HttpStatus.GONE, error.getStatusCode());

        assertTrue(service.validarCodigo(
                nueva.codigo()).isActiva());

        var historial = invitacionRepository
                .findByGrupoId(grupoId);

        assertEquals(2, historial.size());

        assertEquals(1, historial.stream()
                .filter(InvitacionGrupo::isActiva)
                .count());

        var revocada = historial.stream()
                .filter(i -> !i.isActiva())
                .findFirst()
                .orElseThrow();

        assertNotNull(revocada.getFechaRevocacion());
    }

    // 4. MongoDB impide dos invitaciones activas.
    @Test
    void mongoImpideDosInvitacionesActivas() {

        service.generarInvitacion(
                grupoId, participanteId);

        InvitacionGrupo duplicada = new InvitacionGrupo();

        duplicada.setGrupoId(grupoId);
        duplicada.setCreadaPor(participanteId);
        duplicada.setCodigoHash(UUID.randomUUID().toString());
        duplicada.setActiva(true);
        duplicada.setFechaExpiracion(
                Instant.now().plusSeconds(3600));

        assertThrows(
                DuplicateKeyException.class,
                () -> invitacionRepository.save(duplicada));

        assertEquals(1, invitacionRepository
                .findByGrupoIdAndActivaTrue(grupoId)
                .size());
    }

    // 5. MongoDB impide hashes duplicados.
    @Test
    void mongoImpideHashesDuplicados() {

        service.generarInvitacion(
                grupoId, participanteId);

        var original = invitacionRepository
                .findByGrupoId(grupoId)
                .getFirst();

        InvitacionGrupo duplicada = new InvitacionGrupo();

        duplicada.setGrupoId(grupoId);
        duplicada.setCreadaPor(participanteId);
        duplicada.setCodigoHash(original.getCodigoHash());

        // Inactiva para comprobar únicamente el índice del hash.
        duplicada.setActiva(false);

        duplicada.setFechaExpiracion(
                Instant.now().plusSeconds(3600));

        assertThrows(
                DuplicateKeyException.class,
                () -> invitacionRepository.save(duplicada));
    }

    // 6. Rollback si falla la regeneración.
    @Test
    void revierteRegeneracionSiFallaNuevoCodigo() {

        var anterior = service.generarInvitacion(
                grupoId, participanteId);

        doAnswer(invocation -> {

            InvitacionGrupo invitacion =
                    invocation.getArgument(0);

            if (invitacion.getId() == null
                    && invitacion.isActiva()) {

                throw new IllegalStateException(
                        "Fallo simulado al guardar nuevo código");
            }

            return mongoTemplate.save(invitacion);

        }).when(invitacionRepository)
                .save(any(InvitacionGrupo.class));

        try {

            var error = assertThrows(
                    IllegalStateException.class,
                    () -> service.regenerarInvitacion(
                            grupoId, participanteId));

            assertEquals(
                    "Fallo simulado al guardar nuevo código",
                    error.getMessage());

        } finally {

            reset(invitacionRepository);
        }

        var invitacionAnterior = service.validarCodigo(
                anterior.codigo());

        assertTrue(invitacionAnterior.isActiva());
        assertNull(invitacionAnterior.getFechaRevocacion());

        assertEquals(1, invitacionRepository
                .findByGrupoId(grupoId).size());
    }

    @AfterEach
    void limpiar() {

        assertEquals(
                "gestion_cumpleanos_multigrupos_test",
                mongoTemplate.getDb().getName());

        if (grupoId != null) {

            invitacionRepository.deleteAll(
                    invitacionRepository.findByGrupoId(grupoId));

            membresiaRepository.deleteAll(
                    membresiaRepository
                            .findByGrupoIdAndActivoTrue(grupoId));

            grupoRepository.deleteById(grupoId);
        }

        if (participanteId != null) {

            participanteRepository.deleteById(participanteId);
        }
    }
}