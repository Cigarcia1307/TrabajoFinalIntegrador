package com.colectaapp.backend.grupos;

import com.colectaapp.backend.aportes.Aporte;
import com.colectaapp.backend.auth.Rol;
import com.colectaapp.backend.colectas.CicloLectivo;
import com.colectaapp.backend.colectas.CicloLectivoRepository;
import com.colectaapp.backend.colectas.Colecta;
import com.colectaapp.backend.colectas.ColectaGrupoService;
import com.colectaapp.backend.colectas.ColectaRepository;
import com.colectaapp.backend.participantes.Beneficiario;
import com.colectaapp.backend.participantes.Participante;
import com.colectaapp.backend.participantes.ParticipanteRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class AdministracionGrupoServiceTest {

    private GrupoService grupoService;
    private MembresiaGrupoRepository membresiaRepository;
    private ParticipanteRepository participanteRepository;
    private CicloLectivoRepository cicloRepository;
    private ColectaRepository colectaRepository;
    private ColectaGrupoService colectaGrupoService;
    private SolicitudGrupoRepository solicitudRepository;
    private AdministracionGrupoService administracionService;
    private MembresiaGrupo membresia;
    private Participante participante;
    private CicloLectivo ciclo;

    @BeforeEach
    void preparar() {
        grupoService = mock(GrupoService.class);
        membresiaRepository = mock(MembresiaGrupoRepository.class);
        participanteRepository = mock(ParticipanteRepository.class);
        cicloRepository = mock(CicloLectivoRepository.class);
        colectaRepository = mock(ColectaRepository.class);
        colectaGrupoService = mock(ColectaGrupoService.class);
        solicitudRepository = mock(SolicitudGrupoRepository.class);
        administracionService = new AdministracionGrupoService(
                grupoService, membresiaRepository, participanteRepository,
                cicloRepository, colectaRepository, colectaGrupoService,
                solicitudRepository);

        Beneficiario hijo = new Beneficiario();
        hijo.setId("hijo-1");
        hijo.setNombre("Sofia");
        participante = new Participante();
        participante.setId("padre-1");
        participante.setActivo(true);
        participante.setHijos(List.of(hijo));

        membresia = new MembresiaGrupo();
        membresia.setGrupoId("grupo-1");
        membresia.setParticipanteId("padre-1");
        membresia.setActivo(true);
        membresia.setHijosIds(List.of());

        ciclo = new CicloLectivo();
        ciclo.setId("ciclo-1");
        ciclo.setGrupoId("grupo-1");

        when(membresiaRepository.findByGrupoIdAndParticipanteId(
                "grupo-1", "padre-1")).thenReturn(Optional.of(membresia));
        when(participanteRepository.findById("padre-1"))
                .thenReturn(Optional.of(participante));
        when(cicloRepository.findByGrupoIdAndActivoTrue("grupo-1"))
                .thenReturn(Optional.of(ciclo));
        when(solicitudRepository.save(any(SolicitudGrupo.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void creaSolicitudYNoCambiaLosHijosMientrasHayDeudaPendiente() {
        Colecta colecta = new Colecta();
        colecta.setAportes(List.of(new Aporte("padre-1", true, 0, null, false)));
        when(colectaRepository.findByGrupoId("grupo-1"))
                .thenReturn(List.of(colecta));
        when(solicitudRepository.existsByGrupoIdAndParticipanteIdAndEstado(
                "grupo-1", "padre-1", SolicitudGrupo.PENDIENTE))
                .thenReturn(false);

        var resultado = administracionService.cambiarHijos(
                "grupo-1", "padre-1", List.of("hijo-1"));

        assertEquals(SolicitudGrupo.PENDIENTE, resultado.estado());
        assertEquals(List.of("hijo-1"), resultado.hijosIds());
        assertEquals(List.of(), membresia.getHijosIds());
        verify(grupoService, never()).asociarHijosAlGrupo(
                any(), any(), any());
    }

    @Test
    void aplicaCambioCuandoNoHayPagosPendientesYSincronizaLaRueda() {
        when(colectaRepository.findByGrupoId("grupo-1"))
                .thenReturn(List.of());
        when(grupoService.asociarHijosAlGrupo(
                "grupo-1", "padre-1", List.of("hijo-1")))
                .thenReturn(membresia);

        var resultado = administracionService.cambiarHijos(
                "grupo-1", "padre-1", List.of("hijo-1"));

        assertEquals("APLICADO", resultado.estado());
        verify(colectaGrupoService).generarOSincronizar("grupo-1", "ciclo-1");
    }

    @Test
    void aprobarCambioAplicaLaSolicitudYLaMarcaResuelta() {
        membresia.setRol(Rol.ADMINISTRADOR);
        SolicitudGrupo solicitud = new SolicitudGrupo();
        solicitud.setId("solicitud-1");
        solicitud.setGrupoId("grupo-1");
        solicitud.setParticipanteId("padre-1");
        solicitud.setTipo(SolicitudGrupo.CAMBIO_HIJOS);
        solicitud.setHijosIds(List.of("hijo-1"));
        when(solicitudRepository.findById("solicitud-1"))
                .thenReturn(Optional.of(solicitud));
        when(cicloRepository.findByGrupoIdAndActivoTrue("grupo-1"))
                .thenReturn(Optional.of(ciclo));
        when(solicitudRepository.save(any(SolicitudGrupo.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(grupoService.asociarHijosAlGrupo(
                "grupo-1", "padre-1", List.of("hijo-1")))
                .thenReturn(membresia);

        var resultado = administracionService.resolver(
                "grupo-1", "padre-1", "solicitud-1", true);

        assertEquals(SolicitudGrupo.APROBADA, resultado.estado());
        verify(grupoService).asociarHijosAlGrupo(
                "grupo-1", "padre-1", List.of("hijo-1"));
        verify(colectaGrupoService).generarOSincronizar("grupo-1", "ciclo-1");
    }

    @Test
    void aprobarBajaDesactivaMembresiaSinEliminarDeudasRegistradas() {
        membresia.setRol(Rol.PARTICIPANTE);
        MembresiaGrupo admin = new MembresiaGrupo();
        admin.setGrupoId("grupo-1");
        admin.setParticipanteId("admin-1");
        admin.setRol(Rol.ADMINISTRADOR);
        admin.setActivo(true);
        when(membresiaRepository.findByGrupoIdAndParticipanteId(
                "grupo-1", "admin-1")).thenReturn(Optional.of(admin));

        SolicitudGrupo solicitud = new SolicitudGrupo();
        solicitud.setId("solicitud-baja");
        solicitud.setGrupoId("grupo-1");
        solicitud.setParticipanteId("padre-1");
        solicitud.setTipo(SolicitudGrupo.BAJA);
        when(solicitudRepository.findById("solicitud-baja"))
                .thenReturn(Optional.of(solicitud));
        when(solicitudRepository.save(any(SolicitudGrupo.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        var resultado = administracionService.resolver(
                "grupo-1", "admin-1", "solicitud-baja", true);

        assertEquals(SolicitudGrupo.APROBADA, resultado.estado());
        assertFalse(membresia.isActivo());
        verify(colectaRepository, never()).delete(any(Colecta.class));
    }
}
