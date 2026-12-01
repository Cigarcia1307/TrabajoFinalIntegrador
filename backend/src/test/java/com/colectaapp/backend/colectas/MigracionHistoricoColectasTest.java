package com.colectaapp.backend.colectas;

import com.colectaapp.backend.aportes.Aporte;
import com.colectaapp.backend.grupos.Grupo;
import com.colectaapp.backend.grupos.GrupoRepository;
import com.colectaapp.backend.grupos.MembresiaGrupo;
import com.colectaapp.backend.grupos.MembresiaGrupoRepository;
import com.colectaapp.backend.participantes.Beneficiario;
import com.colectaapp.backend.participantes.Participante;
import com.colectaapp.backend.participantes.ParticipanteRepository;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.result.UpdateResult;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.data.mongodb.core.MongoTemplate;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class MigracionHistoricoColectasTest {

    private MongoTemplate mongoTemplate;
    private ColectaRepository colectaRepository;
    private CicloLectivoRepository cicloRepository;
    private GrupoRepository grupoRepository;
    private MembresiaGrupoRepository membresiaRepository;
    private ParticipanteRepository participanteRepository;
    private MigracionHistoricoColectas migracion;
    private Colecta colecta;

    @BeforeEach
    void preparar() {
        mongoTemplate = mock(MongoTemplate.class);
        MongoDatabase database = mock(MongoDatabase.class);
        when(mongoTemplate.getDb()).thenReturn(database);
        when(database.getName()).thenReturn("gestion_cumpleanos_multigrupos_test");

        colectaRepository = mock(ColectaRepository.class);
        cicloRepository = mock(CicloLectivoRepository.class);
        grupoRepository = mock(GrupoRepository.class);
        membresiaRepository = mock(MembresiaGrupoRepository.class);
        participanteRepository = mock(ParticipanteRepository.class);
        migracion = new MigracionHistoricoColectas(
                mongoTemplate, colectaRepository, cicloRepository,
                grupoRepository, membresiaRepository, participanteRepository);

        Beneficiario beneficiario = new Beneficiario(
                "hijo-1", "Hijo", LocalDate.of(2020, 6, 30), null);
        Participante padre = participante("padre-1", List.of(beneficiario));
        Participante recaudador = participante("recaudador-1", List.of());
        Participante aportante = participante("aportante-1", List.of());
        when(participanteRepository.findAll())
                .thenReturn(List.of(padre, recaudador, aportante));

        Grupo grupo = new Grupo();
        grupo.setId("grupo-1");
        grupo.setActivo(true);
        when(grupoRepository.findAll()).thenReturn(List.of(grupo));
        when(membresiaRepository.findAll()).thenReturn(List.of(
                membresia("grupo-1", "padre-1"),
                membresia("grupo-1", "recaudador-1"),
                membresia("grupo-1", "aportante-1")));

        CicloLectivo ciclo = new CicloLectivo();
        ciclo.setId("ciclo-1");
        ciclo.setGrupoId("grupo-1");
        ciclo.setFechaInicio(LocalDate.of(2026, 1, 1));
        ciclo.setFechaFin(LocalDate.of(2026, 12, 31));
        when(cicloRepository.findAll()).thenReturn(List.of(ciclo));

        colecta = new Colecta();
        colecta.setId("colecta-legacy");
        colecta.setPadreId("padre-1");
        colecta.setRecaudadorId("recaudador-1");
        colecta.setBeneficiarioNombre("Hijo");
        colecta.setFechaCumpleanos(LocalDate.of(2026, 6, 30));
        colecta.setAportes(List.of(Aporte.nuevo("aportante-1")));
        when(colectaRepository.findAllLegadas()).thenReturn(List.of(colecta));
        when(colectaRepository.findByGrupoIdAndCicloLectivoIdAndBeneficiarioId(
                "grupo-1", "ciclo-1", "hijo-1")).thenReturn(Optional.empty());
    }

    @Test
    void simulacionNoModificaLaBase() {
        migracion.run(new DefaultApplicationArguments(new String[0]));

        verify(mongoTemplate, never()).updateFirst(
                any(), any(), eq(Colecta.class));
    }

    @Test
    void ejecucionSoloVinculaUnaColectaConGrupoCicloYBeneficiarioUnicos() {
        UpdateResult resultado = mock(UpdateResult.class);
        when(resultado.getModifiedCount()).thenReturn(1L);
        when(mongoTemplate.updateFirst(any(), any(), eq(Colecta.class)))
                .thenReturn(resultado);

        migracion.run(new DefaultApplicationArguments(
                new String[]{"--execute"}));

        verify(mongoTemplate).updateFirst(any(), any(), eq(Colecta.class));
    }

    @Test
    void noModificaUnaColectaCuandoHayMasDeUnGrupoCandidato() {
        Grupo otroGrupo = new Grupo();
        otroGrupo.setId("grupo-2");
        otroGrupo.setActivo(true);
        Grupo grupoUno = new Grupo();
        grupoUno.setId("grupo-1");
        grupoUno.setActivo(true);
        when(grupoRepository.findAll()).thenReturn(List.of(grupoUno, otroGrupo));
        when(membresiaRepository.findAll()).thenReturn(List.of(
                membresia("grupo-1", "padre-1"),
                membresia("grupo-1", "recaudador-1"),
                membresia("grupo-1", "aportante-1"),
                membresia("grupo-2", "padre-1"),
                membresia("grupo-2", "recaudador-1"),
                membresia("grupo-2", "aportante-1")));

        migracion.run(new DefaultApplicationArguments(
                new String[]{"--execute"}));

        verify(mongoTemplate, never()).updateFirst(
                any(), any(), eq(Colecta.class));
    }

    private static Participante participante(
            String id, List<Beneficiario> hijos) {
        Participante participante = new Participante();
        participante.setId(id);
        participante.setActivo(true);
        participante.setHijos(hijos);
        return participante;
    }

    private static MembresiaGrupo membresia(String grupoId, String participanteId) {
        MembresiaGrupo membresia = new MembresiaGrupo();
        membresia.setGrupoId(grupoId);
        membresia.setParticipanteId(participanteId);
        membresia.setActivo(true);
        return membresia;
    }
}
