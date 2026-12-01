package com.colectaapp.backend.colectas;

import com.colectaapp.backend.auth.Rol;
import com.colectaapp.backend.aportes.Aporte;
import com.colectaapp.backend.grupos.Grupo;
import com.colectaapp.backend.grupos.GrupoRepository;
import com.colectaapp.backend.grupos.MembresiaGrupo;
import com.colectaapp.backend.grupos.MembresiaGrupoRepository;
import com.colectaapp.backend.indices.votacion.VotacionIndice;
import com.colectaapp.backend.indices.votacion.VotacionIndiceRepository;
import com.colectaapp.backend.participantes.Beneficiario;
import com.colectaapp.backend.participantes.Participante;
import com.colectaapp.backend.participantes.ParticipanteRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ColectaGrupoServiceTest {

    private ColectaRepository colectas;
    private CicloLectivoRepository ciclos;
    private GrupoRepository grupos;
    private MembresiaGrupoRepository membresias;
    private ParticipanteRepository participantes;
    private VotacionIndiceRepository votaciones;
    private ColectaGrupoService service;

    @BeforeEach
    void preparar() {
        colectas = mock(ColectaRepository.class);
        ciclos = mock(CicloLectivoRepository.class);
        grupos = mock(GrupoRepository.class);
        membresias = mock(MembresiaGrupoRepository.class);
        participantes = mock(ParticipanteRepository.class);
        votaciones = mock(VotacionIndiceRepository.class);
        service = new ColectaGrupoService(
                colectas, ciclos, grupos, membresias, participantes, votaciones,
                new AsignacionRecaudadorService());

        CicloLectivo ciclo = new CicloLectivo();
        ciclo.setId("ciclo-1");
        ciclo.setGrupoId("grupo-1");
        ciclo.setFechaInicio(LocalDate.of(2026, 8, 1));
        ciclo.setFechaFin(LocalDate.of(2027, 7, 31));
        ciclo.setActivo(true);
        when(ciclos.findById("ciclo-1")).thenReturn(Optional.of(ciclo));

        Grupo grupo = new Grupo();
        grupo.setId("grupo-1");
        grupo.setActivo(true);
        grupo.setCreadoPor("admin");
        when(grupos.findById("grupo-1")).thenReturn(Optional.of(grupo));

        VotacionIndice votacion = new VotacionIndice();
        votacion.setEstado(VotacionIndice.CERRADA);
        votacion.setIndiceElegido("nafta_ypf");
        votacion.setCantidadUnidades(5.0);
        when(votaciones.findByGrupoIdAndCicloLectivoId("grupo-1", "ciclo-1"))
                .thenReturn(Optional.of(votacion));

        MembresiaGrupo admin = membresia("admin", Rol.ADMINISTRADOR, "hijo-admin");
        MembresiaGrupo familiaUno = membresia("familia-1", Rol.PARTICIPANTE, "hijo-1");
        MembresiaGrupo familiaDos = membresia("familia-2", Rol.PARTICIPANTE, "hijo-2");
        when(membresias.findByGrupoIdAndActivoTrue("grupo-1"))
                .thenReturn(List.of(admin, familiaUno, familiaDos));

        when(participantes.findById("admin"))
                .thenReturn(Optional.of(participante("admin", "hijo-admin", "Hijo Admin",
                        LocalDate.of(2018, 10, 10))));
        when(participantes.findById("familia-1"))
                .thenReturn(Optional.of(participante("familia-1", "hijo-1", "Hijo Uno",
                        LocalDate.of(2019, 1, 15))));
        when(participantes.findById("familia-2"))
                .thenReturn(Optional.of(participante("familia-2", "hijo-2", "Hijo Dos",
                        LocalDate.of(2020, 2, 29))));
        when(colectas.findByGrupoIdAndCicloLectivoId("grupo-1", "ciclo-1"))
                .thenReturn(List.of());
        when(colectas.saveAll(any())).thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void generaRuedaDelCicloConAdminPrimeroYFebrero29AlPrimeroDeMarzo() {
        List<Colecta> resultado = service.generarOSincronizar("grupo-1", "ciclo-1");

        assertThat(resultado).hasSize(3);
        assertThat(resultado).extracting(Colecta::getBeneficiarioNombre)
                .containsExactly("Hijo Admin", "Hijo Uno", "Hijo Dos");
        assertThat(resultado).extracting(Colecta::getFechaCumpleanos)
                .containsExactly(
                        LocalDate.of(2026, 10, 10),
                        LocalDate.of(2027, 1, 15),
                        LocalDate.of(2027, 3, 1));
        assertThat(resultado.get(0).getRecaudadorId()).isEqualTo("familia-1");
        assertThat(resultado).allSatisfy(colecta -> {
            assertThat(colecta.getGrupoId()).isEqualTo("grupo-1");
            assertThat(colecta.getCicloLectivoId()).isEqualTo("ciclo-1");
            assertThat(colecta.getEstadoColecta()).isEqualTo("en_recaudacion");
        });
    }

    @Test
    void noGeneraLaRuedaMientrasLaVotacionSigaAbierta() {
        VotacionIndice abierta = new VotacionIndice();
        abierta.setEstado(VotacionIndice.ABIERTA);
        when(votaciones.findByGrupoIdAndCicloLectivoId("grupo-1", "ciclo-1"))
                .thenReturn(Optional.of(abierta));

        assertThat(service.generarOSincronizar("grupo-1", "ciclo-1")).isEmpty();
    }

    @Test
    void conservaDeudasDeBeneficiariosDesasociadosYDesactivaColectasSinMovimientos() {
        Colecta sinMovimientos = colectaDesasociada(
                "hijo-sin-movimientos", Aporte.nuevo("familia-1"));
        Colecta conDeuda = colectaDesasociada(
                "hijo-con-deuda", new Aporte("familia-1", true, 0, null, false));
        Aporte aportePagado = new Aporte("familia-1", true, 100, "2026-01-01", true);
        Colecta conPago = colectaDesasociada("hijo-con-pago", aportePagado);
        when(colectas.findByGrupoIdAndCicloLectivoId("grupo-1", "ciclo-1"))
                .thenReturn(List.of(sinMovimientos, conDeuda, conPago));

        service.generarOSincronizar("grupo-1", "ciclo-1");

        assertThat(sinMovimientos.isActivo()).isFalse();
        assertThat(conDeuda.isActivo()).isTrue();
        assertThat(conPago.isActivo()).isTrue();
    }

    private static Colecta colectaDesasociada(String beneficiarioId, Aporte aporte) {
        Colecta colecta = new Colecta();
        colecta.setGrupoId("grupo-1");
        colecta.setCicloLectivoId("ciclo-1");
        colecta.setBeneficiarioId(beneficiarioId);
        colecta.setEstadoColecta("en_recaudacion");
        colecta.setActivo(true);
        colecta.setAportes(List.of(aporte));
        return colecta;
    }

    private static MembresiaGrupo membresia(
            String participanteId, Rol rol, String hijoId) {
        MembresiaGrupo membresia = new MembresiaGrupo();
        membresia.setGrupoId("grupo-1");
        membresia.setParticipanteId(participanteId);
        membresia.setRol(rol);
        membresia.setActivo(true);
        membresia.setHijosIds(List.of(hijoId));
        return membresia;
    }

    private static Participante participante(
            String id, String hijoId, String nombre, LocalDate fechaNacimiento) {
        Participante participante = new Participante();
        participante.setId(id);
        participante.setActivo(true);
        participante.setHijos(List.of(new Beneficiario(
                hijoId, nombre, fechaNacimiento, null)));
        return participante;
    }
}
