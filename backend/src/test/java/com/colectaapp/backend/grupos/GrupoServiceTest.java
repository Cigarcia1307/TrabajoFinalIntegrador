package com.colectaapp.backend.grupos;

import com.colectaapp.backend.auth.Rol;
import com.colectaapp.backend.participantes.Beneficiario;
import com.colectaapp.backend.participantes.Participante;
import com.colectaapp.backend.participantes.ParticipanteRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class GrupoServiceTest {

    private GrupoRepository grupoRepository;
    private MembresiaGrupoRepository membresiaRepository;
    private ParticipanteRepository participanteRepository;

    private GrupoService grupoService;

    private Grupo grupo;
    private Participante participante;
    private MembresiaGrupo membresia;

    @BeforeEach
    void prepararDatos() {

        grupoRepository = mock(GrupoRepository.class);
        membresiaRepository = mock(MembresiaGrupoRepository.class);
        participanteRepository = mock(ParticipanteRepository.class);

        grupoService = new GrupoService(
                grupoRepository,
                membresiaRepository,
                participanteRepository);

        grupo = new Grupo();
        grupo.setId("grupo-1");
        grupo.setNombre("Colorin Colorado");
        grupo.setActivo(true);

        Beneficiario hijo1 = new Beneficiario();
        hijo1.setId("hijo-1");
        hijo1.setNombre("Sofia");

        Beneficiario hijo2 = new Beneficiario();
        hijo2.setId("hijo-2");
        hijo2.setNombre("Mateo");

        participante = new Participante();
        participante.setId("padre-1");
        participante.setActivo(true);
        participante.setHijos(List.of(hijo1, hijo2));

        membresia = new MembresiaGrupo();
        membresia.setGrupoId("grupo-1");
        membresia.setParticipanteId("padre-1");
        membresia.setActivo(true);
        membresia.setRol(Rol.ADMINISTRADOR);

        when(grupoRepository.findById("grupo-1"))
                .thenReturn(Optional.of(grupo));

        when(participanteRepository.findById("padre-1"))
                .thenReturn(Optional.of(participante));

        when(membresiaRepository.findByGrupoIdAndParticipanteId(
                "grupo-1", "padre-1"))
                .thenReturn(Optional.of(membresia));

        when(membresiaRepository.save(any(MembresiaGrupo.class)))
                .thenAnswer(invocacion -> invocacion.getArgument(0));
    }

    @Test
    void permiteAsociarUnHijoPropio() {

        MembresiaGrupo resultado = grupoService.asociarHijosAlGrupo(
                "grupo-1", "padre-1", List.of("hijo-1"));

        assertEquals(List.of("hijo-1"), resultado.getHijosIds());

        verify(membresiaRepository).save(membresia);
    }

    @Test
    void permiteAsociarDosHijosPropios() {

        MembresiaGrupo resultado = grupoService.asociarHijosAlGrupo(
                "grupo-1", "padre-1", List.of("hijo-1", "hijo-2"));

        assertEquals(2, resultado.getHijosIds().size());

        assertTrue(resultado.getHijosIds().contains("hijo-1"));
        assertTrue(resultado.getHijosIds().contains("hijo-2"));
    }

    @Test
    void rechazaHijoAjeno() {

        assertThrows(IllegalArgumentException.class, () ->
                grupoService.asociarHijosAlGrupo(
                        "grupo-1", "padre-1", List.of("hijo-ajeno")));

        verify(membresiaRepository, never())
                .save(any(MembresiaGrupo.class));
    }

    @Test
    void rechazaHijosDuplicados() {

        assertThrows(IllegalArgumentException.class, () ->
                grupoService.asociarHijosAlGrupo(
                        "grupo-1", "padre-1",
                        List.of("hijo-1", "hijo-1")));

        verify(membresiaRepository, never())
                .save(any(MembresiaGrupo.class));
    }

    @Test
    void rechazaListaVacia() {

        assertThrows(IllegalArgumentException.class, () ->
                grupoService.asociarHijosAlGrupo(
                        "grupo-1", "padre-1", List.of()));

        verify(membresiaRepository, never())
                .save(any(MembresiaGrupo.class));
    }

    @Test
    void rechazaGrupoInexistente() {

        when(grupoRepository.findById("grupo-1"))
                .thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () ->
                grupoService.asociarHijosAlGrupo(
                        "grupo-1", "padre-1", List.of("hijo-1")));

        verify(membresiaRepository, never())
                .save(any(MembresiaGrupo.class));
    }

    @Test
    void rechazaGrupoInactivo() {

        grupo.setActivo(false);

        assertThrows(IllegalArgumentException.class, () ->
                grupoService.asociarHijosAlGrupo(
                        "grupo-1", "padre-1", List.of("hijo-1")));

        verify(membresiaRepository, never())
                .save(any(MembresiaGrupo.class));
    }

    @Test
    void rechazaParticipanteInactivo() {

        participante.setActivo(false);

        assertThrows(IllegalArgumentException.class, () ->
                grupoService.asociarHijosAlGrupo(
                        "grupo-1", "padre-1", List.of("hijo-1")));

        verify(membresiaRepository, never())
                .save(any(MembresiaGrupo.class));
    }

    @Test
    void rechazaParticipanteSinMembresia() {

        when(membresiaRepository.findByGrupoIdAndParticipanteId(
                "grupo-1", "padre-1"))
                .thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () ->
                grupoService.asociarHijosAlGrupo(
                        "grupo-1", "padre-1", List.of("hijo-1")));

        verify(membresiaRepository, never())
                .save(any(MembresiaGrupo.class));
    }

    @Test
    void rechazaMembresiaInactiva() {

        membresia.setActivo(false);

        assertThrows(IllegalArgumentException.class, () ->
                grupoService.asociarHijosAlGrupo(
                        "grupo-1", "padre-1", List.of("hijo-1")));

        verify(membresiaRepository, never())
                .save(any(MembresiaGrupo.class));
    }

    @Test
    void conservaRolOriginal() {

        MembresiaGrupo resultado = grupoService.asociarHijosAlGrupo(
                "grupo-1", "padre-1", List.of("hijo-1"));

        assertEquals(Rol.ADMINISTRADOR, resultado.getRol());
    }

    @Test
    void permiteAsociarHijosEnGruposDiferentes() {

        Grupo segundoGrupo = new Grupo();
        segundoGrupo.setId("grupo-2");
        segundoGrupo.setNombre("Raya y Rayita");
        segundoGrupo.setActivo(true);

        MembresiaGrupo segundaMembresia = new MembresiaGrupo();
        segundaMembresia.setGrupoId("grupo-2");
        segundaMembresia.setParticipanteId("padre-1");
        segundaMembresia.setActivo(true);
        segundaMembresia.setRol(Rol.PARTICIPANTE);

        when(grupoRepository.findById("grupo-2"))
                .thenReturn(Optional.of(segundoGrupo));

        when(membresiaRepository.findByGrupoIdAndParticipanteId(
                "grupo-2", "padre-1"))
                .thenReturn(Optional.of(segundaMembresia));

        grupoService.asociarHijosAlGrupo(
                "grupo-1", "padre-1", List.of("hijo-1"));

        grupoService.asociarHijosAlGrupo(
                "grupo-2", "padre-1", List.of("hijo-2"));

        assertEquals(List.of("hijo-1"), membresia.getHijosIds());
        assertEquals(List.of("hijo-2"), segundaMembresia.getHijosIds());

        assertEquals(Rol.ADMINISTRADOR, membresia.getRol());
        assertEquals(Rol.PARTICIPANTE, segundaMembresia.getRol());
    }
}