package com.colectaapp.backend.grupos;

import com.colectaapp.backend.auth.Rol;
import com.colectaapp.backend.colectas.CicloLectivo;
import com.colectaapp.backend.colectas.CicloLectivoRepository;
import com.colectaapp.backend.indices.dto.IndicesDtos.*;
import com.colectaapp.backend.indices.votacion.VotacionGrupoService;
import com.colectaapp.backend.participantes.Participante;
import com.colectaapp.backend.participantes.ParticipanteRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class IngresoGrupoServiceTest {

    private InvitacionGrupoService invitacionService;
    private GrupoRepository grupoRepository;
    private MembresiaGrupoRepository membresiaRepository;
    private ParticipanteRepository participanteRepository;
    private GrupoService grupoService;
    private CicloLectivoRepository cicloRepository;
    private VotacionGrupoService votacionService;

    private IngresoGrupoService service;

    private Grupo grupo;
    private Participante participante;
    private MembresiaGrupo membresia;
    private CicloLectivo ciclo;
    private InvitacionGrupo invitacion;

    private static final String GRUPO_ID = "grupo-1";
    private static final String PADRE_ID = "padre-2";
    private static final String CICLO_ID = "ciclo-1";
    private static final String CODIGO = "codigo-test";
    private static final String VOTACION_ID = "votacion-1";
    private static final String INDICE = "nafta_ypf";

    private static final List<String> HIJOS_IDS =
            List.of("hijo-1");

    @BeforeEach
    void preparar() {

        invitacionService = mock(InvitacionGrupoService.class);
        grupoRepository = mock(GrupoRepository.class);
        membresiaRepository = mock(MembresiaGrupoRepository.class);
        participanteRepository = mock(ParticipanteRepository.class);
        grupoService = mock(GrupoService.class);
        cicloRepository = mock(CicloLectivoRepository.class);
        votacionService = mock(VotacionGrupoService.class);

        service = new IngresoGrupoService(
                invitacionService,
                grupoRepository,
                membresiaRepository,
                participanteRepository,
                grupoService,
                cicloRepository,
                votacionService);

        grupo = new Grupo();
        grupo.setId(GRUPO_ID);
        grupo.setNombre("Colorin Colorado");
        grupo.setActivo(true);

        participante = new Participante();
        participante.setId(PADRE_ID);
        participante.setActivo(true);

        membresia = new MembresiaGrupo();
        membresia.setGrupoId(GRUPO_ID);
        membresia.setParticipanteId(PADRE_ID);
        membresia.setRol(Rol.PARTICIPANTE);
        membresia.setActivo(true);
        membresia.setHijosIds(HIJOS_IDS);

        ciclo = new CicloLectivo();
        ciclo.setId(CICLO_ID);
        ciclo.setGrupoId(GRUPO_ID);
        ciclo.setActivo(true);

        invitacion = new InvitacionGrupo();
        invitacion.setGrupoId(GRUPO_ID);
        invitacion.setActiva(true);

        when(participanteRepository.findById(PADRE_ID))
                .thenReturn(Optional.of(participante));

        when(invitacionService.validarCodigo(CODIGO))
                .thenReturn(invitacion);

        when(grupoRepository.findById(GRUPO_ID))
                .thenReturn(Optional.of(grupo));

        when(membresiaRepository
                .findByGrupoIdAndParticipanteId(GRUPO_ID, PADRE_ID))
                .thenReturn(Optional.empty());

        when(cicloRepository
                .findByGrupoIdAndActivoTrue(GRUPO_ID))
                .thenReturn(Optional.of(ciclo));

        when(membresiaRepository.save(any(MembresiaGrupo.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        when(grupoService.asociarHijosAlGrupo(
                GRUPO_ID, PADRE_ID, HIJOS_IDS))
                .thenReturn(membresia);

        configurarVotacion("abierta");

        when(votacionService.votar(
                GRUPO_ID, CICLO_ID, PADRE_ID, INDICE))
                .thenReturn(crearRespuestaVotacion(
                        "abierta", INDICE));
    }

    private VotacionGrupoResponse crearRespuestaVotacion(
            String estado,
            String miVoto) {

        boolean cerrada = "cerrada".equals(estado);
        boolean abierta = "abierta".equals(estado);

        return new VotacionGrupoResponse(
                VOTACION_ID,
                GRUPO_ID,
                CICLO_ID,
                estado,
                LocalDate.now(),
                Instant.now().plusSeconds(864000),
                cerrada ? LocalDate.now() : null,
                List.of(
                        new ResultadoOpcion(
                                "nafta_ypf", 5.0,
                                miVoto == null ? 1 : 2),
                        new ResultadoOpcion(
                                "dolar_mep", 5.0, 0),
                        new ResultadoOpcion(
                                "cajita_feliz", 1.0, 0)),
                miVoto,
                miVoto == null ? 1 : 2,
                2,
                cerrada ? INDICE : null,
                cerrada ? 5.0 : null,
                abierta,
                false);
    }

    private void configurarVotacion(String estado) {

        when(votacionService.consultar(
                GRUPO_ID, CICLO_ID, PADRE_ID))
                .thenReturn(
                        crearRespuestaVotacion(estado, null));
    }

    private IngresoGrupoService.IngresoGrupoResponse ingresar(
            boolean aceptaCondiciones) {

        return service.ingresarAlGrupo(
                CODIGO,
                PADRE_ID,
                HIJOS_IDS,
                aceptaCondiciones,
                aceptaCondiciones ? null : INDICE,
                VOTACION_ID,
                aceptaCondiciones ? INDICE : null,
                aceptaCondiciones ? 5.0 : null);
    }

    private void verificarErrorSinGuardar(HttpStatus estado) {

        var error = assertThrows(
                ResponseStatusException.class,
                () -> ingresar(false));

        assertEquals(estado, error.getStatusCode());

        verify(membresiaRepository, never())
                .save(any(MembresiaGrupo.class));
    }

    // 1. Ingreso correcto con voto obligatorio.
    @Test
    void ingresaCorrectamenteConVotacionAbierta() {

        var respuesta = ingresar(false);

        assertEquals(GRUPO_ID, respuesta.grupo().getId());
        assertEquals(CICLO_ID, respuesta.cicloLectivoId());
        assertEquals(HIJOS_IDS, respuesta.hijosIds());
        assertEquals(INDICE, respuesta.votacion().miVoto());
        assertFalse(respuesta.requiereVotar());

        var captor = ArgumentCaptor
                .forClass(MembresiaGrupo.class);

        verify(membresiaRepository).save(captor.capture());

        var guardada = captor.getValue();

        assertEquals(GRUPO_ID, guardada.getGrupoId());
        assertEquals(PADRE_ID, guardada.getParticipanteId());
        assertEquals(Rol.PARTICIPANTE, guardada.getRol());
        assertTrue(guardada.isActivo());

        verify(grupoService).asociarHijosAlGrupo(
                GRUPO_ID, PADRE_ID, HIJOS_IDS);

        verify(votacionService).votar(
                GRUPO_ID, CICLO_ID, PADRE_ID, INDICE);
    }

    // 2. Cuenta inactiva.
    @Test
    void rechazaCuentaInactiva() {

        participante.setActivo(false);

        verificarErrorSinGuardar(HttpStatus.FORBIDDEN);

        verifyNoInteractions(invitacionService);
    }

    // 3. Cuenta inexistente.
    @Test
    void rechazaCuentaInexistente() {

        when(participanteRepository.findById(PADRE_ID))
                .thenReturn(Optional.empty());

        verificarErrorSinGuardar(HttpStatus.FORBIDDEN);
    }

    // 4. Código inexistente.
    @Test
    void rechazaCodigoInexistente() {

        when(invitacionService.validarCodigo(CODIGO))
                .thenThrow(new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Código inválido."));

        verificarErrorSinGuardar(HttpStatus.NOT_FOUND);
    }

    // 5. Código vencido.
    @Test
    void rechazaCodigoVencido() {

        when(invitacionService.validarCodigo(CODIGO))
                .thenThrow(new ResponseStatusException(
                        HttpStatus.GONE,
                        "Código vencido."));

        verificarErrorSinGuardar(HttpStatus.GONE);
    }

    // 6. Código revocado.
    @Test
    void rechazaCodigoRevocado() {

        when(invitacionService.validarCodigo(CODIGO))
                .thenThrow(new ResponseStatusException(
                        HttpStatus.GONE,
                        "Código revocado."));

        verificarErrorSinGuardar(HttpStatus.GONE);
    }

    // 7. Grupo inactivo.
    @Test
    void rechazaGrupoInactivo() {

        grupo.setActivo(false);

        verificarErrorSinGuardar(HttpStatus.NOT_FOUND);
    }

    // 8. Membresía duplicada.
    @Test
    void rechazaMembresiaDuplicada() {

        when(membresiaRepository
                .findByGrupoIdAndParticipanteId(GRUPO_ID, PADRE_ID))
                .thenReturn(Optional.of(membresia));

        verificarErrorSinGuardar(HttpStatus.CONFLICT);
    }

    // 9. Membresía inactiva.
    @Test
    void rechazaMembresiaInactiva() {

        membresia.setActivo(false);

        when(membresiaRepository
                .findByGrupoIdAndParticipanteId(GRUPO_ID, PADRE_ID))
                .thenReturn(Optional.of(membresia));

        verificarErrorSinGuardar(HttpStatus.FORBIDDEN);
    }

    // 10. Grupo sin ciclo activo.
    @Test
    void rechazaGrupoSinCicloActivo() {

        when(cicloRepository
                .findByGrupoIdAndActivoTrue(GRUPO_ID))
                .thenReturn(Optional.empty());

        verificarErrorSinGuardar(HttpStatus.CONFLICT);
    }

    // 11. Hijos ajenos.
    @Test
    void rechazaHijosAjenos() {

        when(grupoService.asociarHijosAlGrupo(
                GRUPO_ID, PADRE_ID, HIJOS_IDS))
                .thenThrow(new IllegalArgumentException(
                        "El hijo no pertenece al participante."));

        assertThrows(
                IllegalArgumentException.class,
                () -> ingresar(false));

        verifyNoInteractions(votacionService);
    }

    // 12. Votación cerrada sin aceptar condiciones.
    @Test
    void rechazaIngresoSinAceptarCondiciones() {

        configurarVotacion("cerrada");

        var error = assertThrows(
                ResponseStatusException.class,
                () -> ingresar(false));

        assertEquals(
                HttpStatus.BAD_REQUEST,
                error.getStatusCode());
    }

    // 13. Votación cerrada con condiciones aceptadas.
    @Test
    void permiteIngresoAceptandoCondiciones() {

        configurarVotacion("cerrada");

        var respuesta = ingresar(true);

        assertEquals(GRUPO_ID, respuesta.grupo().getId());
        assertEquals("cerrada", respuesta.votacion().estado());
        assertEquals(INDICE, respuesta.votacion().indiceElegido());
        assertFalse(respuesta.requiereVotar());

        verify(membresiaRepository)
                .save(any(MembresiaGrupo.class));

        verify(votacionService, never()).votar(
                anyString(), anyString(),
                anyString(), anyString());
    }

    // 14. Votación abierta sin seleccionar índice.
    @Test
    void rechazaIngresoSinVotoObligatorio() {

        var error = assertThrows(
                ResponseStatusException.class,
                () -> service.ingresarAlGrupo(
                        CODIGO,
                        PADRE_ID,
                        HIJOS_IDS,
                        false,
                        null,
                        VOTACION_ID,
                        null,
                        null));

        assertEquals(
                HttpStatus.BAD_REQUEST,
                error.getStatusCode());

        verify(votacionService, never()).votar(
                anyString(), anyString(),
                anyString(), anyString());
    }

    // 15. Índice inválido.
    @Test
    void rechazaVotoInvalido() {

        when(votacionService.votar(
                GRUPO_ID, CICLO_ID, PADRE_ID, "invalido"))
                .thenThrow(new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "La opción seleccionada no es válida."));

        var error = assertThrows(
                ResponseStatusException.class,
                () -> service.ingresarAlGrupo(
                        CODIGO,
                        PADRE_ID,
                        HIJOS_IDS,
                        false,
                        "invalido",
                        VOTACION_ID,
                        null,
                        null));

        assertEquals(
                HttpStatus.BAD_REQUEST,
                error.getStatusCode());
    }

    // 16. Identificador de votación desactualizado.
    @Test
    void rechazaVotacionDesactualizada() {

        var error = assertThrows(
                ResponseStatusException.class,
                () -> service.ingresarAlGrupo(
                        CODIGO,
                        PADRE_ID,
                        HIJOS_IDS,
                        false,
                        INDICE,
                        "votacion-anterior",
                        null,
                        null));

        assertEquals(
                HttpStatus.CONFLICT,
                error.getStatusCode());

        verify(votacionService, never()).votar(
                anyString(), anyString(),
                anyString(), anyString());
    }

    // 17. Índice aceptado diferente del vigente.
    @Test
    void rechazaIndiceAceptadoIncorrecto() {

        configurarVotacion("cerrada");

        var error = assertThrows(
                ResponseStatusException.class,
                () -> service.ingresarAlGrupo(
                        CODIGO,
                        PADRE_ID,
                        HIJOS_IDS,
                        true,
                        null,
                        VOTACION_ID,
                        "dolar_mep",
                        5.0));

        assertEquals(
                HttpStatus.CONFLICT,
                error.getStatusCode());
    }

    // 18. Cantidad aceptada diferente de la vigente.
    @Test
    void rechazaCantidadAceptadaIncorrecta() {

        configurarVotacion("cerrada");

        var error = assertThrows(
                ResponseStatusException.class,
                () -> service.ingresarAlGrupo(
                        CODIGO,
                        PADRE_ID,
                        HIJOS_IDS,
                        true,
                        null,
                        VOTACION_ID,
                        INDICE,
                        10.0));

        assertEquals(
                HttpStatus.CONFLICT,
                error.getStatusCode());
    }

    // 19. Votación pendiente de desempate.
    @Test
    void rechazaIngresoDuranteDesempate() {

        configurarVotacion("pendiente_desempate");

        var error = assertThrows(
                ResponseStatusException.class,
                () -> ingresar(false));

        assertEquals(
                HttpStatus.CONFLICT,
                error.getStatusCode());

        verify(votacionService, never()).votar(
                anyString(), anyString(),
                anyString(), anyString());
    }

    // 20. MongoDB detecta una membresía duplicada.
    @Test
    void rechazaDuplicadoDetectadoPorMongoDB() {

        when(membresiaRepository.save(
                any(MembresiaGrupo.class)))
                .thenThrow(new DuplicateKeyException(
                        "Membresía duplicada"));

        var error = assertThrows(
                ResponseStatusException.class,
                () -> ingresar(false));

        assertEquals(
                HttpStatus.CONFLICT,
                error.getStatusCode());

        verifyNoInteractions(grupoService);
        verifyNoInteractions(votacionService);
    }

    // 21. El plazo vence antes de registrar el voto.
    @Test
    void rechazaIngresoSiVenceElPlazoAlVotar() {

        when(votacionService.votar(
                GRUPO_ID, CICLO_ID, PADRE_ID, INDICE))
                .thenThrow(new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "El plazo de votación ha finalizado."));

        var error = assertThrows(
                ResponseStatusException.class,
                () -> ingresar(false));

        assertEquals(
                HttpStatus.CONFLICT,
                error.getStatusCode());
    }
}