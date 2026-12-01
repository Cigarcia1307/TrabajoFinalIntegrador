package com.colectaapp.backend;

import com.colectaapp.backend.colectas.CicloLectivoRepository;
import com.colectaapp.backend.colectas.Colecta;
import com.colectaapp.backend.colectas.ColectaGrupoService;
import com.colectaapp.backend.colectas.ColectaRepository;
import com.colectaapp.backend.congelamiento.PrecioReferencia;
import com.colectaapp.backend.congelamiento.PrecioReferenciaRepository;
import com.colectaapp.backend.grupos.Grupo;
import com.colectaapp.backend.grupos.GrupoRepository;
import com.colectaapp.backend.grupos.MembresiaGrupo;
import com.colectaapp.backend.grupos.MembresiaGrupoRepository;
import com.colectaapp.backend.grupos.SolicitudGrupo;
import com.colectaapp.backend.grupos.SolicitudGrupoRepository;
import com.colectaapp.backend.indices.cotizaciones.CotizacionCargada;
import com.colectaapp.backend.indices.cotizaciones.CotizacionCargadaRepository;
import com.colectaapp.backend.indices.votacion.VotacionIndice;
import com.colectaapp.backend.indices.votacion.VotacionIndiceRepository;
import com.colectaapp.backend.participantes.Participante;
import com.colectaapp.backend.participantes.ParticipanteRepository;
import com.mongodb.client.MongoDatabase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class DemoDataSeederTest {

    private MongoTemplate mongoTemplate;
    private ParticipanteRepository participanteRepository;
    private GrupoRepository grupoRepository;
    private MembresiaGrupoRepository membresiaRepository;
    private CicloLectivoRepository cicloRepository;
    private VotacionIndiceRepository votacionRepository;
    private ColectaRepository colectaRepository;
    private ColectaGrupoService colectaGrupoService;
    private CotizacionCargadaRepository cotizacionRepository;
    private PrecioReferenciaRepository precioReferenciaRepository;
    private SolicitudGrupoRepository solicitudRepository;
    private PasswordEncoder passwordEncoder;
    private MongoDatabase database;

    @BeforeEach
    void preparar() {
        mongoTemplate = mock(MongoTemplate.class);
        database = mock(MongoDatabase.class);
        when(mongoTemplate.getDb()).thenReturn(database);
        participanteRepository = mock(ParticipanteRepository.class);
        grupoRepository = mock(GrupoRepository.class);
        membresiaRepository = mock(MembresiaGrupoRepository.class);
        cicloRepository = mock(CicloLectivoRepository.class);
        votacionRepository = mock(VotacionIndiceRepository.class);
        colectaRepository = mock(ColectaRepository.class);
        colectaGrupoService = mock(ColectaGrupoService.class);
        cotizacionRepository = mock(CotizacionCargadaRepository.class);
        precioReferenciaRepository = mock(PrecioReferenciaRepository.class);
        solicitudRepository = mock(SolicitudGrupoRepository.class);
        passwordEncoder = mock(PasswordEncoder.class);

        when(participanteRepository.findByEmail(anyString()))
                .thenReturn(Optional.empty());
        when(participanteRepository.save(any(Participante.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(grupoRepository.findById(anyString())).thenReturn(Optional.empty());
        when(grupoRepository.save(any(Grupo.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(membresiaRepository.findByGrupoIdAndParticipanteId(anyString(), anyString()))
                .thenReturn(Optional.empty());
        when(membresiaRepository.save(any(MembresiaGrupo.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(cicloRepository.findById(anyString())).thenReturn(Optional.empty());
        when(votacionRepository.findByGrupoIdAndCicloLectivoId(anyString(), anyString()))
                .thenReturn(Optional.empty());
        when(votacionRepository.save(any(VotacionIndice.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(colectaRepository.save(any(Colecta.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(cotizacionRepository.findFirstByIndiceAndFecha(anyString(), any()))
                .thenReturn(Optional.empty());
        when(cotizacionRepository.save(any(CotizacionCargada.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(precioReferenciaRepository.findByColectaId(anyString()))
                .thenReturn(Optional.empty());
        when(precioReferenciaRepository.save(any(PrecioReferencia.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(solicitudRepository.findById(anyString())).thenReturn(Optional.empty());
        when(solicitudRepository.save(any(SolicitudGrupo.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(passwordEncoder.encode("clave-local"))
                .thenReturn("hash-de-prueba");
    }

    @Test
    void noPermiteCargarEnUnaBaseDistintaDeLaDePruebas() {
        when(database.getName()).thenReturn("gestion_cumpleanos");
        DemoDataSeeder seeder = crearSeeder("clave-local");

        assertThrows(IllegalStateException.class, () -> seeder.run());
        verifyNoInteractions(participanteRepository, grupoRepository,
                membresiaRepository, cicloRepository, votacionRepository,
                colectaRepository, colectaGrupoService);
    }

    @Test
    void cargaDosGruposCuentasVotacionesYColectasConEstadosVariados() {
        when(database.getName()).thenReturn("gestion_cumpleanos_multigrupos_test");
        when(colectaGrupoService.generarOSincronizar(
                eq("6f0000000000000000000001"),
                eq("6f0000000000000000000003")))
                .thenReturn(colectasDemo());

        crearSeeder("clave-local").run();

        assertEquals(6, capturarParticipantes().size());
        assertEquals(2, capturarGrupos().size());
        assertEquals(10, capturarMembresias().size());

        List<VotacionIndice> votaciones = capturarVotaciones();
        assertEquals(2, votaciones.size());
        assertTrue(votaciones.stream().anyMatch(v ->
                VotacionIndice.CERRADA.equals(v.getEstado())));
        assertTrue(votaciones.stream().anyMatch(v ->
                VotacionIndice.ABIERTA.equals(v.getEstado())));

        List<Colecta> colectas = capturarColectas();
        assertEquals(7, colectas.size());
        assertEquals(4, colectas.stream()
                .filter(c -> "cerrada".equals(c.getEstadoColecta()))
                .count());
        assertEquals(3, colectas.stream()
                .filter(c -> "en_recaudacion".equals(c.getEstadoColecta()))
                .count());
        assertTrue(colectas.stream().anyMatch(c ->
                c.getMontoIndividualPesos() > 0));
        assertTrue(colectas.stream().anyMatch(c ->
                c.getMontoIndividualPesos() == 0));
        assertTrue(colectas.stream().flatMap(c -> c.getAportes().stream())
                .anyMatch(a -> a.isPagado()));
        assertTrue(colectas.stream().flatMap(c -> c.getAportes().stream())
                .anyMatch(a -> Boolean.FALSE.equals(a.getParticipa())));
        assertFalse(capturarSolicitudes().isEmpty());
    }

    private DemoDataSeeder crearSeeder(String password) {
        return new DemoDataSeeder(
                mongoTemplate, participanteRepository, grupoRepository,
                membresiaRepository, cicloRepository, votacionRepository,
                colectaRepository, colectaGrupoService, cotizacionRepository,
                precioReferenciaRepository, solicitudRepository,
                passwordEncoder, password);
    }

    private List<Colecta> colectasDemo() {
        List<Colecta> colectas = new ArrayList<>();
        for (int i = 1; i <= 7; i++) {
            Colecta colecta = new Colecta();
            colecta.setId(String.format("6f00000000000000000000%02d", i + 30));
            colecta.setOrdenEnLaRueda(i);
            colecta.setPadreId(String.format("6f00000000000000000000%02d", i + 10));
            colecta.setBeneficiarioId("d5000000-0000-4000-8000-000000000001");
            colecta.setFechaCumpleanos(LocalDate.now().minusDays(30L - i));
            colectas.add(colecta);
        }
        return colectas;
    }

    private List<Participante> capturarParticipantes() {
        var captor = org.mockito.ArgumentCaptor.forClass(Participante.class);
        verify(participanteRepository, times(6)).save(captor.capture());
        return captor.getAllValues();
    }

    private List<Grupo> capturarGrupos() {
        var captor = org.mockito.ArgumentCaptor.forClass(Grupo.class);
        verify(grupoRepository, times(2)).save(captor.capture());
        return captor.getAllValues();
    }

    private List<MembresiaGrupo> capturarMembresias() {
        var captor = org.mockito.ArgumentCaptor.forClass(MembresiaGrupo.class);
        verify(membresiaRepository, times(10)).save(captor.capture());
        return captor.getAllValues();
    }

    private List<VotacionIndice> capturarVotaciones() {
        var captor = org.mockito.ArgumentCaptor.forClass(VotacionIndice.class);
        verify(votacionRepository, times(2)).save(captor.capture());
        return captor.getAllValues();
    }

    private List<Colecta> capturarColectas() {
        var captor = org.mockito.ArgumentCaptor.forClass(Colecta.class);
        verify(colectaRepository, times(7)).save(captor.capture());
        return captor.getAllValues();
    }

    private List<SolicitudGrupo> capturarSolicitudes() {
        var captor = org.mockito.ArgumentCaptor.forClass(SolicitudGrupo.class);
        verify(solicitudRepository).save(captor.capture());
        return captor.getAllValues();
    }
}
