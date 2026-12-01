package com.colectaapp.backend.indices.votacion;

import com.colectaapp.backend.auth.Rol;
import com.colectaapp.backend.colectas.CicloLectivo;
import com.colectaapp.backend.colectas.CicloLectivoRepository;
import com.colectaapp.backend.grupos.Grupo;
import com.colectaapp.backend.grupos.GrupoRepository;
import com.colectaapp.backend.grupos.MembresiaGrupo;
import com.colectaapp.backend.grupos.MembresiaGrupoRepository;
import com.colectaapp.backend.indices.dto.IndicesDtos.*;
import com.colectaapp.backend.participantes.Participante;
import com.colectaapp.backend.participantes.ParticipanteRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class VotacionGrupoServiceTest {

    private VotacionIndiceRepository repository;
    private GrupoRepository grupoRepository;
    private MembresiaGrupoRepository membresiaRepository;
    private CicloLectivoRepository cicloRepository;
    private ParticipanteRepository participanteRepository;

    private VotacionGrupoService service;
    private MembresiaGrupo administrador;
    private MembresiaGrupo participante;
    private VotacionIndice votacion;

    @BeforeEach
    void preparar() {

        repository = mock(VotacionIndiceRepository.class);
        grupoRepository = mock(GrupoRepository.class);
        membresiaRepository = mock(MembresiaGrupoRepository.class);
        cicloRepository = mock(CicloLectivoRepository.class);
        participanteRepository = mock(ParticipanteRepository.class);

        service = new VotacionGrupoService(
                repository,
                grupoRepository,
                membresiaRepository,
                cicloRepository,
                participanteRepository);

        Grupo grupo = new Grupo();
        grupo.setId("grupo-1");
        grupo.setActivo(true);

        when(grupoRepository.findById("grupo-1"))
                .thenReturn(Optional.of(grupo));

        Participante admin = new Participante();
        admin.setId("admin-1");
        admin.setActivo(true);

        Participante padre = new Participante();
        padre.setId("padre-1");
        padre.setActivo(true);

        when(participanteRepository.findById("admin-1"))
                .thenReturn(Optional.of(admin));

        when(participanteRepository.findById("padre-1"))
                .thenReturn(Optional.of(padre));

        administrador = new MembresiaGrupo();
        administrador.setGrupoId("grupo-1");
        administrador.setParticipanteId("admin-1");
        administrador.setRol(Rol.ADMINISTRADOR);
        administrador.setActivo(true);

        participante = new MembresiaGrupo();
        participante.setGrupoId("grupo-1");
        participante.setParticipanteId("padre-1");
        participante.setRol(Rol.PARTICIPANTE);
        participante.setActivo(true);

        when(membresiaRepository
                .findByGrupoIdAndParticipanteId("grupo-1", "admin-1"))
                .thenReturn(Optional.of(administrador));

        when(membresiaRepository
                .findByGrupoIdAndParticipanteId("grupo-1", "padre-1"))
                .thenReturn(Optional.of(participante));

        when(membresiaRepository
                .findByGrupoIdAndActivoTrue("grupo-1"))
                .thenReturn(List.of(administrador, participante));

        CicloLectivo ciclo = new CicloLectivo();
        ciclo.setId("ciclo-1");
        ciclo.setGrupoId("grupo-1");
        ciclo.setAnio(2026);
        ciclo.setActivo(true);

        when(cicloRepository.findById("ciclo-1"))
                .thenReturn(Optional.of(ciclo));

        votacion = new VotacionIndice();
        votacion.setId("votacion-1");
        votacion.setGrupoId("grupo-1");
        votacion.setCicloLectivoId("ciclo-1");
        votacion.setEstado(VotacionIndice.ABIERTA);
        votacion.setFechaApertura(LocalDate.now());
        votacion.setFechaVencimiento(
                Instant.now().plus(10, ChronoUnit.DAYS));

        votacion.setOpciones(List.of(
                new VotacionIndice.Opcion("nafta_ypf", 5),
                new VotacionIndice.Opcion("dolar_mep", 5),
                new VotacionIndice.Opcion("cajita_feliz", 1)));

        votacion.setVotos(new ArrayList<>());

        when(repository.findByGrupoIdAndCicloLectivoId(
                "grupo-1", "ciclo-1"))
                .thenReturn(Optional.of(votacion));

        when(repository.save(any(VotacionIndice.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
    }

    private NuevaVotacionRequest opcionesValidas() {

        return new NuevaVotacionRequest(List.of(
                new OpcionRequest("nafta_ypf", 5.0),
                new OpcionRequest("dolar_mep", 5.0),
                new OpcionRequest("cajita_feliz", 1.0)));
    }

    private void vencerVotacion() {
        votacion.setFechaVencimiento(
                Instant.now().minusSeconds(60));
    }

    private void agregarVoto(String padreId, String indice) {

        votacion.getVotos().add(
                new VotacionIndice.Voto(
                        padreId, indice, LocalDate.now()));
    }

    // 1. Apertura correcta.
    @Test
    void administradorPuedeAbrirVotacion() {

        var respuesta = service.abrir(
                "grupo-1", "ciclo-1",
                "admin-1", opcionesValidas());

        assertEquals("grupo-1", respuesta.grupoId());
        assertEquals("ciclo-1", respuesta.cicloLectivoId());
        assertEquals(VotacionIndice.ABIERTA, respuesta.estado());
        assertEquals(3, respuesta.opciones().size());
        assertTrue(respuesta.puedeVotar());
    }

    // 2. Duración de diez días.
    @Test
    void votacionDuraDiezDias() {

        Instant antes = Instant.now();

        var respuesta = service.abrir(
                "grupo-1", "ciclo-1",
                "admin-1", opcionesValidas());

        Instant despues = Instant.now();

        assertFalse(respuesta.fechaVencimiento()
                .isBefore(antes.plus(10, ChronoUnit.DAYS)));

        assertFalse(respuesta.fechaVencimiento()
                .isAfter(despues.plus(10, ChronoUnit.DAYS)));
    }

    // 3. Cantidades inválidas.
    @Test
    void rechazaCantidadNegativa() {

        var pedido = new NuevaVotacionRequest(List.of(
                new OpcionRequest("nafta_ypf", -5.0),
                new OpcionRequest("dolar_mep", 5.0),
                new OpcionRequest("cajita_feliz", 1.0)));

        var error = assertThrows(
                ResponseStatusException.class,
                () -> service.abrir(
                        "grupo-1", "ciclo-1", "admin-1", pedido));

        assertEquals(HttpStatus.BAD_REQUEST, error.getStatusCode());

        verify(repository, never()).save(any(VotacionIndice.class));
    }

    // 4. Opciones repetidas.
    @Test
    void rechazaOpcionesDuplicadas() {

        var pedido = new NuevaVotacionRequest(List.of(
                new OpcionRequest("nafta_ypf", 5.0),
                new OpcionRequest("nafta_ypf", 3.0),
                new OpcionRequest("cajita_feliz", 1.0)));

        var error = assertThrows(
                ResponseStatusException.class,
                () -> service.abrir(
                        "grupo-1", "ciclo-1", "admin-1", pedido));

        assertEquals(HttpStatus.BAD_REQUEST, error.getStatusCode());
    }

    // 5. Una sola votación por ciclo y grupo.
    @Test
    void rechazaVotacionDuplicada() {

        when(repository.existsByGrupoIdAndCicloLectivoId(
                "grupo-1", "ciclo-1"))
                .thenReturn(true);

        var error = assertThrows(
                ResponseStatusException.class,
                () -> service.abrir(
                        "grupo-1", "ciclo-1",
                        "admin-1", opcionesValidas()));

        assertEquals(HttpStatus.CONFLICT, error.getStatusCode());
    }

    // 6. Permisos de apertura.
    @Test
    void participanteComunNoPuedeAbrirVotacion() {

        var error = assertThrows(
                ResponseStatusException.class,
                () -> service.abrir(
                        "grupo-1", "ciclo-1",
                        "padre-1", opcionesValidas()));

        assertEquals(HttpStatus.FORBIDDEN, error.getStatusCode());
    }

    // 7. Registrar voto.
    @Test
    void participantePuedeVotar() {

        var respuesta = service.votar(
                "grupo-1", "ciclo-1",
                "padre-1", "nafta_ypf");

        assertEquals("nafta_ypf", respuesta.miVoto());
        assertEquals(1, respuesta.cantidadVotaron());
        assertEquals(2, respuesta.cantidadParticipantes());
    }

    // 8. Modificar voto sin duplicarlo.
    @Test
    void participantePuedeCambiarSuVoto() {

        service.votar(
                "grupo-1", "ciclo-1",
                "padre-1", "nafta_ypf");

        var respuesta = service.votar(
                "grupo-1", "ciclo-1",
                "padre-1", "cajita_feliz");

        assertEquals("cajita_feliz", respuesta.miVoto());
        assertEquals(1, votacion.getVotos().size());
        assertEquals(1, respuesta.cantidadVotaron());
    }

    // 9. Rechazar índice inexistente.
    @Test
    void rechazaOpcionInvalida() {

        var error = assertThrows(
                ResponseStatusException.class,
                () -> service.votar(
                        "grupo-1", "ciclo-1",
                        "padre-1", "indice_inexistente"));

        assertEquals(HttpStatus.BAD_REQUEST, error.getStatusCode());
        assertTrue(votacion.getVotos().isEmpty());
    }

    // 10. Rechazar personas ajenas al grupo.
    @Test
    void personaAjenaNoPuedeVotar() {

        when(membresiaRepository.findByGrupoIdAndParticipanteId(
                "grupo-1", "padre-1"))
                .thenReturn(Optional.empty());

        var error = assertThrows(
                ResponseStatusException.class,
                () -> service.votar(
                        "grupo-1", "ciclo-1",
                        "padre-1", "nafta_ypf"));

        assertEquals(HttpStatus.FORBIDDEN, error.getStatusCode());
    }

    // 11. Rechazar votos fuera del plazo.
    @Test
    void noPermiteVotarDespuesDelVencimiento() {

        vencerVotacion();

        var error = assertThrows(
                ResponseStatusException.class,
                () -> service.votar(
                        "grupo-1", "ciclo-1",
                        "padre-1", "nafta_ypf"));

        assertEquals(HttpStatus.CONFLICT, error.getStatusCode());
        assertTrue(votacion.getVotos().isEmpty());
    }

    // 12. Cierre con ganador.
    @Test
    void votacionVencidaConGanadorSeCierra() {

        agregarVoto("admin-1", "nafta_ypf");
        agregarVoto("padre-1", "nafta_ypf");

        vencerVotacion();

        var respuesta = service.consultar(
                "grupo-1", "ciclo-1", "padre-1");

        assertEquals(VotacionIndice.CERRADA, respuesta.estado());
        assertEquals("nafta_ypf", respuesta.indiceElegido());
        assertEquals(5.0, respuesta.cantidadUnidades(), 0.001);
        assertFalse(respuesta.puedeVotar());
    }

    // 13. Detectar empate.
    @Test
    void empateQuedaPendienteDeResolucion() {

        agregarVoto("admin-1", "nafta_ypf");
        agregarVoto("padre-1", "dolar_mep");

        vencerVotacion();

        var respuesta = service.consultar(
                "grupo-1", "ciclo-1", "admin-1");

        assertEquals(
                VotacionIndice.PENDIENTE_DESEMPATE,
                respuesta.estado());

        assertFalse(respuesta.puedeVotar());
        assertTrue(respuesta.puedeDesempatar());
    }

    // 14. Resolver empate.
    @Test
    void administradorPuedeDesempatar() {

        agregarVoto("admin-1", "nafta_ypf");
        agregarVoto("padre-1", "dolar_mep");

        vencerVotacion();

        var respuesta = service.desempatar(
                "grupo-1", "ciclo-1",
                "admin-1", "dolar_mep");

        assertEquals(VotacionIndice.CERRADA, respuesta.estado());
        assertEquals("dolar_mep", respuesta.indiceElegido());
        assertFalse(respuesta.puedeDesempatar());
    }

    // 15. Participante común no puede desempatar.
    @Test
    void participanteComunNoPuedeDesempatar() {

        votacion.setEstado(VotacionIndice.PENDIENTE_DESEMPATE);

        var error = assertThrows(
                ResponseStatusException.class,
                () -> service.desempatar(
                        "grupo-1", "ciclo-1",
                        "padre-1", "nafta_ypf"));

        assertEquals(HttpStatus.FORBIDDEN, error.getStatusCode());
    }

    // 16. Solo se puede elegir entre opciones empatadas.
    @Test
    void rechazaDesempateConOpcionNoEmpatada() {

        agregarVoto("admin-1", "nafta_ypf");
        agregarVoto("padre-1", "dolar_mep");

        vencerVotacion();

        var error = assertThrows(
                ResponseStatusException.class,
                () -> service.desempatar(
                        "grupo-1", "ciclo-1",
                        "admin-1", "cajita_feliz"));

        assertEquals(HttpStatus.BAD_REQUEST, error.getStatusCode());
    }

    // 17. Procesar votaciones vencidas.
    @Test
    void procesaVotacionesVencidas() {

        agregarVoto("padre-1", "cajita_feliz");
        vencerVotacion();

        when(repository
                .findByEstadoAndFechaVencimientoLessThanEqual(
                        eq(VotacionIndice.ABIERTA),
                        any(Instant.class)))
                .thenReturn(List.of(votacion));

        service.cerrarVotacionesVencidas();

        assertEquals(VotacionIndice.CERRADA, votacion.getEstado());
        assertEquals("cajita_feliz", votacion.getIndiceElegido());

        verify(repository).save(votacion);
    }

    // 18. Independencia entre grupos.
    @Test
    void votacionesDeDistintosGruposSonIndependientes() {

        Grupo otroGrupo = new Grupo();
        otroGrupo.setId("grupo-2");
        otroGrupo.setActivo(true);

        when(grupoRepository.findById("grupo-2"))
                .thenReturn(Optional.of(otroGrupo));

        MembresiaGrupo otraMembresia = new MembresiaGrupo();
        otraMembresia.setGrupoId("grupo-2");
        otraMembresia.setParticipanteId("padre-1");
        otraMembresia.setActivo(true);

        when(membresiaRepository.findByGrupoIdAndParticipanteId(
                "grupo-2", "padre-1"))
                .thenReturn(Optional.of(otraMembresia));

        VotacionIndice otraVotacion = new VotacionIndice();
        otraVotacion.setId("votacion-2");
        otraVotacion.setGrupoId("grupo-2");
        otraVotacion.setCicloLectivoId("ciclo-2");
        otraVotacion.setEstado(VotacionIndice.ABIERTA);
        otraVotacion.setFechaVencimiento(
                Instant.now().plus(10, ChronoUnit.DAYS));
        otraVotacion.setOpciones(votacion.getOpciones());

        when(repository.findByGrupoIdAndCicloLectivoId(
                "grupo-2", "ciclo-2"))
                .thenReturn(Optional.of(otraVotacion));

        service.votar(
                "grupo-1", "ciclo-1",
                "padre-1", "nafta_ypf");

        service.votar(
                "grupo-2", "ciclo-2",
                "padre-1", "cajita_feliz");

        assertEquals(1, votacion.getVotos().size());
        assertEquals(1, otraVotacion.getVotos().size());

        assertEquals("nafta_ypf",
                votacion.getVotos().get(0).getIndice());

        assertEquals("cajita_feliz",
                otraVotacion.getVotos().get(0).getIndice());
    }
}