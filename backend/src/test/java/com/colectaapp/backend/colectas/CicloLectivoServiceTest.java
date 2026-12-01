package com.colectaapp.backend.colectas;

import com.colectaapp.backend.auth.Rol;
import com.colectaapp.backend.grupos.Grupo;
import com.colectaapp.backend.grupos.GrupoRepository;
import com.colectaapp.backend.grupos.MembresiaGrupo;
import com.colectaapp.backend.grupos.MembresiaGrupoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CicloLectivoServiceTest {

    private CicloLectivoRepository cicloRepository;
    private GrupoRepository grupoRepository;
    private MembresiaGrupoRepository membresiaRepository;

    private CicloLectivoService service;
    private Grupo grupo;
    private MembresiaGrupo membresia;

    @BeforeEach
    void configurar() {

        cicloRepository = mock(CicloLectivoRepository.class);
        grupoRepository = mock(GrupoRepository.class);
        membresiaRepository = mock(MembresiaGrupoRepository.class);

        service = new CicloLectivoService(
                cicloRepository,
                grupoRepository,
                membresiaRepository
        );

        grupo = new Grupo();
        grupo.setId("grupo1");
        grupo.setActivo(true);

        membresia = new MembresiaGrupo();
        membresia.setGrupoId("grupo1");
        membresia.setParticipanteId("padre1");
        membresia.setRol(Rol.ADMINISTRADOR);
        membresia.setActivo(true);

        when(grupoRepository.findById("grupo1"))
                .thenReturn(Optional.of(grupo));

        when(membresiaRepository
                .findByGrupoIdAndParticipanteId("grupo1", "padre1"))
                .thenReturn(Optional.of(membresia));

        when(cicloRepository.findByGrupoId("grupo1"))
                .thenReturn(List.of());

        when(cicloRepository.save(any(CicloLectivo.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void cicloComienzaEnMarzo() {

        CicloLectivo ciclo = service.crearCiclo(
                "grupo1", "padre1",
                LocalDate.of(2026, 3, 1)
        );

        assertEquals(LocalDate.of(2026, 3, 1),
                ciclo.getFechaInicio());

        assertEquals(LocalDate.of(2027, 2, 28),
                ciclo.getFechaFin());

        assertEquals("grupo1", ciclo.getGrupoId());
        assertEquals(2026, ciclo.getAnio());
        assertTrue(ciclo.isActivo());
    }

    @Test
    void cicloComienzaEnFebrero() {

        CicloLectivo ciclo = service.crearCiclo(
                "grupo1", "padre1",
                LocalDate.of(2026, 2, 15)
        );

        assertEquals(LocalDate.of(2027, 2, 14),
                ciclo.getFechaFin());
    }

    @Test
    void cicloContemplaAnioBisiesto() {

        CicloLectivo ciclo = service.crearCiclo(
                "grupo1", "padre1",
                LocalDate.of(2027, 3, 1)
        );

        assertEquals(LocalDate.of(2028, 2, 29),
                ciclo.getFechaFin());
    }

    @Test
    void fechaInicioObligatoria() {

        ResponseStatusException error = assertThrows(
                ResponseStatusException.class,
                () -> service.crearCiclo(
                        "grupo1", "padre1", null
                )
        );

        assertEquals(HttpStatus.BAD_REQUEST,
                error.getStatusCode());

        verify(cicloRepository, never()).save(any());
    }

    @Test
    void grupoInexistente() {

        when(grupoRepository.findById("grupo1"))
                .thenReturn(Optional.empty());

        ResponseStatusException error = assertThrows(
                ResponseStatusException.class,
                () -> service.crearCiclo(
                        "grupo1", "padre1",
                        LocalDate.of(2026, 3, 1)
                )
        );

        assertEquals(HttpStatus.NOT_FOUND,
                error.getStatusCode());
    }

    @Test
    void grupoInactivo() {

        grupo.setActivo(false);

        ResponseStatusException error = assertThrows(
                ResponseStatusException.class,
                () -> service.crearCiclo(
                        "grupo1", "padre1",
                        LocalDate.of(2026, 3, 1)
                )
        );

        assertEquals(HttpStatus.CONFLICT,
                error.getStatusCode());
    }

    @Test
    void participanteAjenoAlGrupo() {

        ResponseStatusException error = assertThrows(
                ResponseStatusException.class,
                () -> service.crearCiclo(
                        "grupo1", "padreAjeno",
                        LocalDate.of(2026, 3, 1)
                )
        );

        assertEquals(HttpStatus.FORBIDDEN,
                error.getStatusCode());
    }

    @Test
    void membresiaInactiva() {

        membresia.setActivo(false);

        ResponseStatusException error = assertThrows(
                ResponseStatusException.class,
                () -> service.crearCiclo(
                        "grupo1", "padre1",
                        LocalDate.of(2026, 3, 1)
                )
        );

        assertEquals(HttpStatus.FORBIDDEN,
                error.getStatusCode());
    }

    @Test
    void participanteComunNoPuedeCrearCiclo() {

        membresia.setRol(Rol.PARTICIPANTE);

        ResponseStatusException error = assertThrows(
                ResponseStatusException.class,
                () -> service.crearCiclo(
                        "grupo1", "padre1",
                        LocalDate.of(2026, 3, 1)
                )
        );

        assertEquals(HttpStatus.FORBIDDEN,
                error.getStatusCode());
    }

    @Test
    void grupoYaTieneCicloActivo() {

        when(cicloRepository
                .existsByGrupoIdAndActivoTrue("grupo1"))
                .thenReturn(true);

        ResponseStatusException error = assertThrows(
                ResponseStatusException.class,
                () -> service.crearCiclo(
                        "grupo1", "padre1",
                        LocalDate.of(2026, 3, 1)
                )
        );

        assertEquals(HttpStatus.CONFLICT,
                error.getStatusCode());

        verify(cicloRepository, never()).save(any());
    }

    @Test
    void noPermiteCiclosSuperpuestos() {

        CicloLectivo anterior = new CicloLectivo();
        anterior.setGrupoId("grupo1");
        anterior.setFechaInicio(LocalDate.of(2026, 3, 1));
        anterior.setFechaFin(LocalDate.of(2027, 2, 28));
        anterior.setActivo(false);

        when(cicloRepository.findByGrupoId("grupo1"))
                .thenReturn(List.of(anterior));

        ResponseStatusException error = assertThrows(
                ResponseStatusException.class,
                () -> service.crearCiclo(
                        "grupo1", "padre1",
                        LocalDate.of(2026, 9, 1)
                )
        );

        assertEquals(HttpStatus.CONFLICT,
                error.getStatusCode());

        verify(cicloRepository, never()).save(any());
    }

    @Test
    void permiteCiclosSimultaneosEnDistintosGrupos() {

        Grupo segundoGrupo = new Grupo();
        segundoGrupo.setId("grupo2");
        segundoGrupo.setActivo(true);

        MembresiaGrupo segundaMembresia = new MembresiaGrupo();
        segundaMembresia.setGrupoId("grupo2");
        segundaMembresia.setParticipanteId("padre1");
        segundaMembresia.setRol(Rol.ADMINISTRADOR);
        segundaMembresia.setActivo(true);

        when(grupoRepository.findById("grupo2"))
                .thenReturn(Optional.of(segundoGrupo));

        when(membresiaRepository
                .findByGrupoIdAndParticipanteId("grupo2", "padre1"))
                .thenReturn(Optional.of(segundaMembresia));

        when(cicloRepository.findByGrupoId("grupo2"))
                .thenReturn(List.of());

        CicloLectivo primero = service.crearCiclo(
                "grupo1", "padre1",
                LocalDate.of(2026, 3, 1)
        );

        when(cicloRepository
                .existsByGrupoIdAndActivoTrue("grupo1"))
                .thenReturn(true);

        CicloLectivo segundo = service.crearCiclo(
                "grupo2", "padre1",
                LocalDate.of(2026, 3, 1)
        );

        assertNotEquals(
                primero.getGrupoId(),
                segundo.getGrupoId()
        );

        assertEquals(
                primero.getFechaInicio(),
                segundo.getFechaInicio()
        );

        verify(cicloRepository, times(2)).save(any());
    }

    @Test
    void participantePuedeConsultarCiclosDeSuGrupo() {

        membresia.setRol(Rol.PARTICIPANTE);

        CicloLectivo ciclo = new CicloLectivo();
        ciclo.setGrupoId("grupo1");

        when(cicloRepository.findByGrupoId("grupo1"))
                .thenReturn(List.of(ciclo));

        List<CicloLectivo> resultado =
                service.listarCiclos("grupo1", "padre1");

        assertEquals(1, resultado.size());
        assertEquals("grupo1", resultado.get(0).getGrupoId());
    }

    @Test
    void participanteNoPuedeConsultarCiclosAjenos() {

        ResponseStatusException error = assertThrows(
                ResponseStatusException.class,
                () -> service.listarCiclos(
                        "grupo1", "padreAjeno"
                )
        );

        assertEquals(HttpStatus.FORBIDDEN,
                error.getStatusCode());

        verify(cicloRepository, never())
                .findByGrupoId(anyString());
    }
}