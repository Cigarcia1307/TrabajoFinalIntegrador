package com.colectaapp.backend.grupos;

import com.colectaapp.backend.auth.Rol;
import com.colectaapp.backend.colectas.CicloLectivo;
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
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties = {
        "spring.mongodb.database=gestion_cumpleanos_multigrupos_test",
        "spring.data.mongodb.auto-index-creation=false"
})
@ActiveProfiles("verificar-mongo")
class IngresoGrupoServiceIntegrationTest {

    @Autowired
    private IngresoGrupoService service;

    @Autowired
    private CreacionGrupoService creacionService;

    @Autowired
    private GrupoRepository grupoRepository;

    @Autowired
    private MembresiaGrupoRepository membresiaRepository;

    @Autowired
    private ParticipanteRepository participanteRepository;

    @Autowired
    private InvitacionGrupoRepository invitacionRepository;

    @Autowired
    private InvitacionGrupoService invitacionService;

    @Autowired
    private VotacionIndiceRepository votacionRepository;

    @Autowired
    private MongoTemplate mongoTemplate;

    private Participante administrador;
    private Participante familia;
    private Participante otraFamilia;

    private CreacionGrupoService.CreacionGrupoResponse grupoCreado;

    private final List<String> participantesTemporales =
            new ArrayList<>();

    private final List<String> gruposTemporales =
            new ArrayList<>();

    @BeforeEach
    void preparar() {

        assertEquals(
                "gestion_cumpleanos_multigrupos_test",
                mongoTemplate.getDb().getName());

        administrador = crearParticipante("Administrador");
        familia = crearParticipante("Familia");
        otraFamilia = crearParticipante("OtraFamilia");

        grupoCreado = crearGrupo();
    }

    private Participante crearParticipante(String nombre) {

        Beneficiario hijo = new Beneficiario(
                "Hijo de " + nombre,
                LocalDate.of(2018, 5, 15));

        hijo.setId(UUID.randomUUID().toString());

        Participante participante = new Participante();

        participante.setNombre(nombre);
        participante.setApellido("Temporal");
        participante.setEmail(
                "ingreso-" + UUID.randomUUID() + "@test.com");

        participante.setActivo(true);
        participante.setRol(Rol.PARTICIPANTE);

        participante.setHijos(
                new ArrayList<>(List.of(hijo)));

        participante = participanteRepository.save(participante);

        participantesTemporales.add(participante.getId());

        return participante;
    }

    private CreacionGrupoService.CreacionGrupoResponse crearGrupo() {

        var opciones = new NuevaVotacionRequest(List.of(
                new OpcionRequest("nafta_ypf", 5.0),
                new OpcionRequest("dolar_mep", 5.0),
                new OpcionRequest("cajita_feliz", 1.0)));

        var respuesta = creacionService.crearGrupoCompleto(
                "Ingreso-Test-" + UUID.randomUUID(),
                administrador.getId(),
                LocalDate.of(2026, 3, 1),
                hijosDe(administrador),
                opciones);

        gruposTemporales.add(respuesta.grupo().getId());

        return respuesta;
    }

    private List<String> hijosDe(Participante participante) {

        return participante.getHijos()
                .stream()
                .map(Beneficiario::getId)
                .toList();
    }

    private String grupoId() {

        return grupoCreado.grupo().getId();
    }

    private String codigo() {

        return grupoCreado.invitacion().codigo();
    }

    private IngresoGrupoService.IngresoGrupoResponse ingresar(
            Participante participante,
            boolean aceptaCondiciones) {

        return service.ingresarAlGrupo(
                codigo(),
                participante.getId(),
                hijosDe(participante),
                aceptaCondiciones,
                aceptaCondiciones ? null : "nafta_ypf",
                grupoCreado.votacion().id(),
                aceptaCondiciones ? "nafta_ypf" : null,
                aceptaCondiciones ? 5.0 : null);
    }

    private void cerrarVotacion() {

        var votacion = votacionRepository
                .findByGrupoIdAndCicloLectivoId(
                        grupoId(),
                        grupoCreado.ciclo().getId())
                .orElseThrow();

        votacion.setEstado(VotacionIndice.CERRADA);
        votacion.setIndiceElegido("nafta_ypf");
        votacion.setCantidadUnidades(5.0);
        votacion.setFechaCierre(LocalDate.now());

        votacionRepository.save(votacion);
    }

    // 1. Ingreso correcto de una familia.
    @Test
    void permiteIngresarConCodigoValido() {

        var respuesta = ingresar(familia, false);

        assertEquals(grupoId(), respuesta.grupo().getId());

        assertEquals(
                hijosDe(familia),
                respuesta.hijosIds());

        assertFalse(respuesta.requiereVotar());
        assertEquals("nafta_ypf", respuesta.votacion().miVoto());
        var guardada = votacionRepository.findByGrupoIdAndCicloLectivoId(
                grupoId(), grupoCreado.ciclo().getId()).orElseThrow();
        assertTrue(guardada.getVotos().stream().anyMatch(v ->
                familia.getId().equals(v.getPadreId())
                        && "nafta_ypf".equals(v.getIndice())));

        var membresia = membresiaRepository
                .findByGrupoIdAndParticipanteId(
                        grupoId(), familia.getId())
                .orElseThrow();

        assertTrue(membresia.isActivo());

        assertEquals(
                Rol.PARTICIPANTE,
                membresia.getRol());

        assertEquals(
                hijosDe(familia),
                membresia.getHijosIds());

        assertEquals(2, membresiaRepository
                .findByGrupoIdAndActivoTrue(grupoId())
                .size());
    }

    // 2. Distintas familias reutilizan el mismo código.
    @Test
    void permiteReutilizarCodigoEntreFamilias() {

        ingresar(familia, false);
        ingresar(otraFamilia, false);

        assertEquals(3, membresiaRepository
                .findByGrupoIdAndActivoTrue(grupoId())
                .size());

        assertTrue(
                invitacionService.validarCodigo(codigo())
                        .isActiva());

        assertEquals(1, invitacionRepository
                .findByGrupoId(grupoId())
                .size());
    }

    // 3. No permite membresías duplicadas.
    @Test
    void rechazaIngresoDuplicado() {

        ingresar(familia, false);

        var error = assertThrows(
                ResponseStatusException.class,
                () -> ingresar(familia, false));

        assertEquals(
                HttpStatus.CONFLICT,
                error.getStatusCode());

        assertEquals(2, membresiaRepository
                .findByGrupoIdAndActivoTrue(grupoId())
                .size());
    }

    // 4. No permite reingresar a una familia dada de baja.
    @Test
    void rechazaReingresoDeMembresiaInactiva() {

        ingresar(familia, false);

        var membresia = membresiaRepository
                .findByGrupoIdAndParticipanteId(
                        grupoId(), familia.getId())
                .orElseThrow();

        membresia.setActivo(false);

        membresiaRepository.save(membresia);

        var error = assertThrows(
                ResponseStatusException.class,
                () -> ingresar(familia, false));

        assertEquals(
                HttpStatus.FORBIDDEN,
                error.getStatusCode());

        var guardada = membresiaRepository
                .findByGrupoIdAndParticipanteId(
                        grupoId(), familia.getId())
                .orElseThrow();

        assertFalse(guardada.isActivo());
    }

    // 5. Rollback si intenta asociar hijos ajenos.
    @Test
    void revierteMembresiaSiSeleccionaHijosAjenos() {

        long membresiasAntes = membresiaRepository.count();

        assertThrows(
                IllegalArgumentException.class,
                () -> service.ingresarAlGrupo(
                        codigo(),
                        familia.getId(),
                        hijosDe(otraFamilia),
                        false, "nafta_ypf", grupoCreado.votacion().id(),
                        null, null));

        assertTrue(membresiaRepository
                .findByGrupoIdAndParticipanteId(
                        grupoId(), familia.getId())
                .isEmpty());

        assertEquals(
                membresiasAntes,
                membresiaRepository.count());
    }

    // 6. Rollback si no acepta las condiciones vigentes.
    @Test
    void revierteMembresiaSiNoAceptaCondiciones() {

        cerrarVotacion();

        long membresiasAntes = membresiaRepository.count();

        var error = assertThrows(
                ResponseStatusException.class,
                () -> ingresar(familia, false));

        assertEquals(
                HttpStatus.BAD_REQUEST,
                error.getStatusCode());

        assertTrue(membresiaRepository
                .findByGrupoIdAndParticipanteId(
                        grupoId(), familia.getId())
                .isEmpty());

        assertEquals(
                membresiasAntes,
                membresiaRepository.count());
    }

    // 7. Ingreso posterior al cierre de la votación.
    @Test
    void permiteIngresoAceptandoCondicionesVigentes() {

        cerrarVotacion();

        var respuesta = ingresar(familia, true);

        assertEquals(
                VotacionIndice.CERRADA,
                respuesta.votacion().estado());

        assertEquals(
                "nafta_ypf",
                respuesta.votacion().indiceElegido());

        assertEquals(
                5.0,
                respuesta.votacion().cantidadUnidades());

        assertFalse(respuesta.requiereVotar());

        assertTrue(membresiaRepository
                .findByGrupoIdAndParticipanteId(
                        grupoId(), familia.getId())
                .isPresent());
    }

    // 8. Una familia puede pertenecer a dos grupos.
    @Test
    void permiteMembresiasIndependientesEnDosGrupos() {

        ingresar(familia, false);

        var segundoGrupo = crearGrupo();

        service.ingresarAlGrupo(
                segundoGrupo.invitacion().codigo(),
                familia.getId(),
                hijosDe(familia),
                false, "nafta_ypf", segundoGrupo.votacion().id(),
                null, null);

        var membresias = membresiaRepository
                .findByParticipanteIdAndActivoTrue(
                        familia.getId());

        assertEquals(2, membresias.size());

        var primera = membresiaRepository
                .findByGrupoIdAndParticipanteId(
                        grupoId(),
                        familia.getId())
                .orElseThrow();

        var segunda = membresiaRepository
                .findByGrupoIdAndParticipanteId(
                        segundoGrupo.grupo().getId(),
                        familia.getId())
                .orElseThrow();

        assertNotEquals(
                primera.getId(),
                segunda.getId());

        assertNotEquals(
                primera.getGrupoId(),
                segunda.getGrupoId());

        primera.setActivo(false);

        membresiaRepository.save(primera);

        var segundaActualizada = membresiaRepository
                .findById(segunda.getId())
                .orElseThrow();

        assertTrue(segundaActualizada.isActivo());

        assertEquals(1, membresiaRepository
                .findByParticipanteIdAndActivoTrue(
                        familia.getId())
                .size());
    }

    @Test
    void revierteIngresoSinVoto() {
        verificarIngresoRechazado(null, grupoCreado.votacion().id(),
                false, null, null, HttpStatus.BAD_REQUEST);
    }

    @Test
    void revierteIngresoConVotoInvalido() {
        verificarIngresoRechazado("invalido", grupoCreado.votacion().id(),
                false, null, null, HttpStatus.BAD_REQUEST);
    }

    @Test
    void revierteIngresoConVotacionDesactualizada() {
        verificarIngresoRechazado("nafta_ypf", "anterior",
                false, null, null, HttpStatus.CONFLICT);
    }

    @Test
    void revierteIngresoConCantidadIncorrecta() {
        cerrarVotacion();
        verificarIngresoRechazado(null, grupoCreado.votacion().id(),
                true, "nafta_ypf", 10.0, HttpStatus.CONFLICT);
    }

    @Test
    void revierteIngresoDuranteDesempate() {
        var votacion = votacionRepository.findByGrupoIdAndCicloLectivoId(
                grupoId(), grupoCreado.ciclo().getId()).orElseThrow();
        votacion.setEstado(VotacionIndice.PENDIENTE_DESEMPATE);
        votacionRepository.save(votacion);
        verificarIngresoRechazado("nafta_ypf", grupoCreado.votacion().id(),
                false, null, null, HttpStatus.CONFLICT);
    }

    private void verificarIngresoRechazado(String indice, String votacionId,
                                           boolean acepta, String indiceAceptado, Double cantidad,
                                           HttpStatus estado) {
        long antes = membresiaRepository.count();
        var error = assertThrows(ResponseStatusException.class,
                () -> service.ingresarAlGrupo(codigo(), familia.getId(),
                        hijosDe(familia), acepta, indice, votacionId,
                        indiceAceptado, cantidad));
        assertEquals(estado, error.getStatusCode());
        assertEquals(antes, membresiaRepository.count());
        assertTrue(membresiaRepository.findByGrupoIdAndParticipanteId(
                grupoId(), familia.getId()).isEmpty());
        var votacion = votacionRepository.findByGrupoIdAndCicloLectivoId(
                grupoId(), grupoCreado.ciclo().getId()).orElseThrow();
        assertFalse(votacion.getVotos().stream().anyMatch(v ->
                familia.getId().equals(v.getPadreId())));
    }

    @AfterEach
    void limpiar() {

        assertEquals(
                "gestion_cumpleanos_multigrupos_test",
                mongoTemplate.getDb().getName());

        for (String grupoId : gruposTemporales) {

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
                    CicloLectivo.class);

            mongoTemplate.remove(
                    Query.query(
                            Criteria.where("grupoId").is(grupoId)),
                    MembresiaGrupo.class);

            grupoRepository.deleteById(grupoId);
        }

        for (String participanteId : participantesTemporales) {

            participanteRepository.deleteById(participanteId);
        }
    }
}
