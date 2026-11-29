package com.colectaapp.backend.grupos;

import com.colectaapp.backend.colectas.CicloLectivo;
import com.colectaapp.backend.colectas.CicloLectivoService;
import com.colectaapp.backend.indices.dto.IndicesDtos.*;
import com.colectaapp.backend.indices.votacion.VotacionGrupoService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CreacionGrupoServiceTest {

    private GrupoService grupoService;
    private CicloLectivoService cicloService;
    private VotacionGrupoService votacionService;

    private CreacionGrupoService service;

    private Grupo grupo;
    private MembresiaGrupo membresia;
    private CicloLectivo ciclo;
    private VotacionGrupoResponse votacion;

    private NuevaVotacionRequest opciones;

    private final String nombre = "Colorin Colorado";
    private final String participanteId = "padre-1";
    private final LocalDate fechaInicio =
            LocalDate.of(2026, 3, 1);

    private final List<String> hijosIds =
            List.of("hijo-1");

    @BeforeEach
    void preparar() {

        grupoService = mock(GrupoService.class);
        cicloService = mock(CicloLectivoService.class);
        votacionService = mock(VotacionGrupoService.class);

        service = new CreacionGrupoService(
                grupoService,
                cicloService,
                votacionService);

        grupo = new Grupo();
        grupo.setId("grupo-1");
        grupo.setNombre(nombre);
        grupo.setCreadoPor(participanteId);

        membresia = new MembresiaGrupo();
        membresia.setGrupoId("grupo-1");
        membresia.setParticipanteId(participanteId);
        membresia.setHijosIds(hijosIds);

        ciclo = new CicloLectivo();
        ciclo.setId("ciclo-1");
        ciclo.setGrupoId("grupo-1");
        ciclo.setFechaInicio(fechaInicio);
        ciclo.setFechaFin(fechaInicio.plusYears(1).minusDays(1));
        ciclo.setAnio(2026);

        opciones = new NuevaVotacionRequest(List.of(
                new OpcionRequest("nafta_ypf", 5.0),
                new OpcionRequest("dolar_mep", 5.0),
                new OpcionRequest("cajita_feliz", 1.0)));

        votacion = new VotacionGrupoResponse(
                "votacion-1",
                "grupo-1",
                "ciclo-1",
                "abierta",
                LocalDate.now(),
                Instant.now().plusSeconds(864000),
                null,
                List.of(
                        new ResultadoOpcion("nafta_ypf", 5.0, 0),
                        new ResultadoOpcion("dolar_mep", 5.0, 0),
                        new ResultadoOpcion("cajita_feliz", 1.0, 0)),
                null,
                0,
                1,
                null,
                null,
                true,
                false);

        when(grupoService.crearGrupo(nombre, participanteId))
                .thenReturn(grupo);

        when(grupoService.asociarHijosAlGrupo(
                "grupo-1", participanteId, hijosIds))
                .thenReturn(membresia);

        when(cicloService.crearCiclo(
                "grupo-1", participanteId, fechaInicio))
                .thenReturn(ciclo);

        when(votacionService.abrir(
                "grupo-1", "ciclo-1",
                participanteId, opciones))
                .thenReturn(votacion);
    }

    private CreacionGrupoService.CreacionGrupoResponse crear() {

        return service.crearGrupoCompleto(
                nombre,
                participanteId,
                fechaInicio,
                hijosIds,
                opciones);
    }

    // 1. Creación completa y orden correcto.
    @Test
    void creaGrupoCompletoCorrectamente() {

        var respuesta = crear();

        assertEquals("grupo-1", respuesta.grupo().getId());
        assertEquals("ciclo-1", respuesta.ciclo().getId());
        assertEquals(hijosIds, respuesta.hijosIds());
        assertEquals("votacion-1", respuesta.votacion().id());
        assertEquals("abierta", respuesta.votacion().estado());
        assertTrue(respuesta.votacion().puedeVotar());

        InOrder orden = inOrder(
                grupoService,
                cicloService,
                votacionService);

        orden.verify(grupoService)
                .crearGrupo(nombre, participanteId);

        orden.verify(grupoService)
                .asociarHijosAlGrupo(
                        "grupo-1", participanteId, hijosIds);

        orden.verify(cicloService)
                .crearCiclo(
                        "grupo-1", participanteId, fechaInicio);

        orden.verify(votacionService)
                .abrir(
                        "grupo-1", "ciclo-1",
                        participanteId, opciones);
    }

    // 2. Error al crear el grupo.
    @Test
    void siFallaGrupoNoContinua() {

        when(grupoService.crearGrupo(nombre, participanteId))
                .thenThrow(new IllegalArgumentException(
                        "No se pudo crear el grupo."));

        assertThrows(
                IllegalArgumentException.class,
                this::crear);

        verify(grupoService, never())
                .asociarHijosAlGrupo(anyString(), anyString(), anyList());

        verifyNoInteractions(cicloService, votacionService);
    }

    // 3. Error al asociar hijos.
    @Test
    void siFallanHijosNoCreaCicloNiVotacion() {

        when(grupoService.asociarHijosAlGrupo(
                "grupo-1", participanteId, hijosIds))
                .thenThrow(new IllegalArgumentException(
                        "El hijo no pertenece al participante."));

        assertThrows(
                IllegalArgumentException.class,
                this::crear);

        verifyNoInteractions(cicloService, votacionService);
    }

    // 4. Error al crear el ciclo.
    @Test
    void siFallaCicloNoAbreVotacion() {

        when(cicloService.crearCiclo(
                "grupo-1", participanteId, fechaInicio))
                .thenThrow(new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "El grupo ya tiene un ciclo activo."));

        var error = assertThrows(
                ResponseStatusException.class,
                this::crear);

        assertEquals(HttpStatus.CONFLICT, error.getStatusCode());

        verifyNoInteractions(votacionService);
    }

    // 5. Error al configurar la votación.
    @Test
    void siFallaVotacionPropagaElError() {

        when(votacionService.abrir(
                "grupo-1", "ciclo-1",
                participanteId, opciones))
                .thenThrow(new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Las cantidades deben ser positivas."));

        var error = assertThrows(
                ResponseStatusException.class,
                this::crear);

        assertEquals(HttpStatus.BAD_REQUEST, error.getStatusCode());

        verify(votacionService).abrir(
                "grupo-1", "ciclo-1",
                participanteId, opciones);
    }
}