package com.colectaapp.backend.grupos;

import com.colectaapp.backend.auth.Rol;
import com.colectaapp.backend.participantes.Participante;
import com.colectaapp.backend.participantes.ParticipanteRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.time.ZoneId;
import java.util.HexFormat;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class InvitacionGrupoServiceTest {

    private InvitacionGrupoRepository invitacionRepository;
    private GrupoRepository grupoRepository;
    private MembresiaGrupoRepository membresiaRepository;
    private ParticipanteRepository participanteRepository;

    private InvitacionGrupoService service;

    private Grupo grupo;
    private Participante participante;
    private MembresiaGrupo membresia;

    private static final String GRUPO_ID = "grupo-1";
    private static final String ADMIN_ID = "padre-1";
    private static final String CODIGO = "codigo-de-prueba";

    @BeforeEach
    void preparar() {

        invitacionRepository = mock(InvitacionGrupoRepository.class);
        grupoRepository = mock(GrupoRepository.class);
        membresiaRepository = mock(MembresiaGrupoRepository.class);
        participanteRepository = mock(ParticipanteRepository.class);

        service = new InvitacionGrupoService(
                invitacionRepository,
                grupoRepository,
                membresiaRepository,
                participanteRepository);

        participante = new Participante();
        participante.setId(ADMIN_ID);
        participante.setActivo(true);

        when(participanteRepository.findById(ADMIN_ID))
                .thenReturn(Optional.of(participante));

        grupo = new Grupo();
        grupo.setId(GRUPO_ID);
        grupo.setActivo(true);

        membresia = new MembresiaGrupo();
        membresia.setGrupoId(GRUPO_ID);
        membresia.setParticipanteId(ADMIN_ID);
        membresia.setRol(Rol.ADMINISTRADOR);
        membresia.setActivo(true);

        when(grupoRepository.findById(GRUPO_ID))
                .thenReturn(Optional.of(grupo));

        when(membresiaRepository
                .findByGrupoIdAndParticipanteId(GRUPO_ID, ADMIN_ID))
                .thenReturn(Optional.of(membresia));

        when(invitacionRepository
                .findByGrupoIdAndActivaTrue(GRUPO_ID))
                .thenReturn(List.of());

        when(invitacionRepository
                .save(any(InvitacionGrupo.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
    }

    private String calcularHash(String codigo) throws Exception {

        return HexFormat.of().formatHex(
                MessageDigest.getInstance("SHA-256")
                        .digest(codigo.getBytes(StandardCharsets.UTF_8)));
    }

    private InvitacionGrupo invitacionValida() throws Exception {

        InvitacionGrupo invitacion = new InvitacionGrupo();

        invitacion.setId("invitacion-1");
        invitacion.setGrupoId(GRUPO_ID);
        invitacion.setCreadaPor(ADMIN_ID);
        invitacion.setCodigoHash(calcularHash(CODIGO));
        invitacion.setActiva(true);
        invitacion.setFechaExpiracion(
                Instant.now().plusSeconds(3600));

        when(invitacionRepository
                .findByCodigoHash(invitacion.getCodigoHash()))
                .thenReturn(Optional.of(invitacion));

        return invitacion;
    }

    // 1. Generación correcta del código.
    @Test
    void generaCodigoCorrectamente() {

        var respuesta = service.generarInvitacion(
                GRUPO_ID, ADMIN_ID);

        assertEquals(GRUPO_ID, respuesta.grupoId());
        assertNotNull(respuesta.codigo());
        assertEquals(22, respuesta.codigo().length());
        assertTrue(respuesta.codigo().matches("[A-Za-z0-9_-]+"));

        verify(invitacionRepository)
                .save(any(InvitacionGrupo.class));
    }

    // 2. Almacena el hash y no el código original.
    @Test
    void almacenaHashDelCodigo() throws Exception {

        var captor = org.mockito.ArgumentCaptor
                .forClass(InvitacionGrupo.class);

        var respuesta = service.generarInvitacion(
                GRUPO_ID, ADMIN_ID);

        verify(invitacionRepository).save(captor.capture());

        InvitacionGrupo guardada = captor.getValue();

        assertNotEquals(
                respuesta.codigo(),
                guardada.getCodigoHash());

        assertEquals(
                calcularHash(respuesta.codigo()),
                guardada.getCodigoHash());

        assertEquals(64, guardada.getCodigoHash().length());
    }

    // 3. Vencimiento a los seis meses.
    @Test
    void venceALosSeisMeses() {

        var respuesta = service.generarInvitacion(
                GRUPO_ID, ADMIN_ID);

        Instant vencimientoEsperado = respuesta.fechaCreacion()
                .atZone(ZoneId.of("America/Argentina/Buenos_Aires"))
                .plusMonths(6)
                .toInstant();

        assertEquals(
                vencimientoEsperado,
                respuesta.fechaExpiracion());
    }

    // 4. No permite otra invitación activa.
    @Test
    void rechazaSegundaInvitacionActiva() throws Exception {

        InvitacionGrupo existente = invitacionValida();

        when(invitacionRepository
                .findByGrupoIdAndActivaTrue(GRUPO_ID))
                .thenReturn(List.of(existente));

        var error = assertThrows(
                ResponseStatusException.class,
                () -> service.generarInvitacion(
                        GRUPO_ID, ADMIN_ID));

        assertEquals(HttpStatus.CONFLICT, error.getStatusCode());

        verify(invitacionRepository, never())
                .save(any(InvitacionGrupo.class));
    }

    // 5. Un participante común no puede generar invitaciones.
    @Test
    void rechazaParticipanteSinPermisos() {

        membresia.setRol(Rol.PARTICIPANTE);

        var error = assertThrows(
                ResponseStatusException.class,
                () -> service.generarInvitacion(
                        GRUPO_ID, ADMIN_ID));

        assertEquals(HttpStatus.FORBIDDEN, error.getStatusCode());

        verify(invitacionRepository, never())
                .save(any(InvitacionGrupo.class));
    }

    // 6. No permite generar códigos para grupos inactivos.
    @Test
    void rechazaGrupoInactivo() {

        grupo.setActivo(false);

        var error = assertThrows(
                ResponseStatusException.class,
                () -> service.generarInvitacion(
                        GRUPO_ID, ADMIN_ID));

        assertEquals(HttpStatus.NOT_FOUND, error.getStatusCode());
    }

    // 7. Valida un código correcto.
    @Test
    void validaCodigoCorrecto() throws Exception {

        InvitacionGrupo esperada = invitacionValida();

        InvitacionGrupo resultado = service.validarCodigo(CODIGO);

        assertEquals(esperada.getId(), resultado.getId());
        assertEquals(GRUPO_ID, resultado.getGrupoId());
        assertTrue(resultado.isActiva());
    }

    // 8. El mismo código puede utilizarse varias veces.
    @Test
    void permiteReutilizarCodigo() throws Exception {

        invitacionValida();

        var primero = service.validarCodigo(CODIGO);
        var segundo = service.validarCodigo(CODIGO);

        assertEquals(primero.getId(), segundo.getId());
        assertTrue(segundo.isActiva());

        verify(invitacionRepository, never())
                .save(any(InvitacionGrupo.class));
    }

    // 9. Rechaza códigos inexistentes.
    @Test
    void rechazaCodigoInexistente() {

        var error = assertThrows(
                ResponseStatusException.class,
                () -> service.validarCodigo("codigo-inexistente"));

        assertEquals(HttpStatus.NOT_FOUND, error.getStatusCode());
    }

    // 10. Rechaza códigos vencidos.
    @Test
    void rechazaCodigoVencido() throws Exception {

        InvitacionGrupo invitacion = invitacionValida();

        invitacion.setFechaExpiracion(
                Instant.now().minusSeconds(1));

        var error = assertThrows(
                ResponseStatusException.class,
                () -> service.validarCodigo(CODIGO));

        assertEquals(HttpStatus.GONE, error.getStatusCode());
    }

    // 11. Rechaza códigos revocados.
    @Test
    void rechazaCodigoRevocado() throws Exception {

        InvitacionGrupo invitacion = invitacionValida();

        invitacion.setActiva(false);
        invitacion.setFechaRevocacion(Instant.now());

        var error = assertThrows(
                ResponseStatusException.class,
                () -> service.validarCodigo(CODIGO));

        assertEquals(HttpStatus.GONE, error.getStatusCode());
    }

    // 12. Rechaza códigos vacíos.
    @Test
    void rechazaCodigoVacio() {

        var error = assertThrows(
                ResponseStatusException.class,
                () -> service.validarCodigo(" "));

        assertEquals(HttpStatus.BAD_REQUEST, error.getStatusCode());

        verifyNoInteractions(invitacionRepository);
    }

    // 13. Regenera el código e invalida el anterior.
    @Test
    void regeneraEInvalidaCodigoAnterior() throws Exception {

        InvitacionGrupo anterior = invitacionValida();

        when(invitacionRepository
                .findByGrupoIdAndActivaTrue(GRUPO_ID))
                .thenReturn(List.of(anterior));

        var respuesta = service.regenerarInvitacion(
                GRUPO_ID, ADMIN_ID);

        assertFalse(anterior.isActiva());
        assertNotNull(anterior.getFechaRevocacion());
        assertNotEquals(CODIGO, respuesta.codigo());

        var captor = org.mockito.ArgumentCaptor
                .forClass(InvitacionGrupo.class);

        verify(invitacionRepository, times(2))
                .save(captor.capture());

        InvitacionGrupo nueva = captor.getAllValues().get(1);

        assertTrue(nueva.isActiva());
        assertEquals(GRUPO_ID, nueva.getGrupoId());

        assertEquals(
                calcularHash(respuesta.codigo()),
                nueva.getCodigoHash());

        var error = assertThrows(
                ResponseStatusException.class,
                () -> service.validarCodigo(CODIGO));

        assertEquals(HttpStatus.GONE, error.getStatusCode());
    }

    // 14. Validación de permisos.
    @Test
    void rechazaCuentaInactiva() {

        participante.setActivo(false);

        var error = assertThrows(
                ResponseStatusException.class,
                () -> service.generarInvitacion(GRUPO_ID, ADMIN_ID));

        assertEquals(HttpStatus.FORBIDDEN, error.getStatusCode());

        verify(invitacionRepository, never())
                .save(any(InvitacionGrupo.class));
    }

    // 15. Validación de permisos.
    @Test
    void rechazaCuentaInexistente() {

        when(participanteRepository.findById(ADMIN_ID))
                .thenReturn(Optional.empty());

        var error = assertThrows(
                ResponseStatusException.class,
                () -> service.generarInvitacion(GRUPO_ID, ADMIN_ID));

        assertEquals(HttpStatus.FORBIDDEN, error.getStatusCode());

        verify(invitacionRepository, never())
                .save(any(InvitacionGrupo.class));
    }

    // 16. Validación de permisos.
    @Test
    void rechazaMembresiaInactiva() {

        membresia.setActivo(false);

        var error = assertThrows(
                ResponseStatusException.class,
                () -> service.generarInvitacion(GRUPO_ID, ADMIN_ID));

        assertEquals(HttpStatus.FORBIDDEN, error.getStatusCode());

        verify(invitacionRepository, never())
                .save(any(InvitacionGrupo.class));
    }

    // 17. Validación de permisos.
    @Test
    void rechazaUsuarioAjenoAlGrupo() {

        when(membresiaRepository
                .findByGrupoIdAndParticipanteId(GRUPO_ID, ADMIN_ID))
                .thenReturn(Optional.empty());

        var error = assertThrows(
                ResponseStatusException.class,
                () -> service.generarInvitacion(GRUPO_ID, ADMIN_ID));

        assertEquals(HttpStatus.FORBIDDEN, error.getStatusCode());

        verify(invitacionRepository, never())
                .save(any(InvitacionGrupo.class));
    }
}
