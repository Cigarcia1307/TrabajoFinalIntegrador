package com.colectaapp.backend.aportes;

import com.colectaapp.backend.aportes.AportesDtos.CambioAporte;
import com.colectaapp.backend.colectas.Colecta;
import com.colectaapp.backend.colectas.ColectaRepository;
import com.colectaapp.backend.grupos.MembresiaGrupo;
import com.colectaapp.backend.grupos.MembresiaGrupoRepository;
import com.colectaapp.backend.participantes.Participante;
import com.colectaapp.backend.participantes.ParticipanteRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AporteGrupoServiceTest {

    private ColectaRepository colectas;
    private ParticipanteRepository participantes;
    private MembresiaGrupoRepository membresias;
    private AporteService service;
    private Colecta colecta;

    @BeforeEach
    void preparar() {
        colectas = mock(ColectaRepository.class);
        participantes = mock(ParticipanteRepository.class);
        membresias = mock(MembresiaGrupoRepository.class);
        service = new AporteService(colectas, participantes, membresias);

        colecta = new Colecta();
        colecta.setId("colecta-1");
        colecta.setGrupoId("grupo-a");
        colecta.setCicloLectivoId("ciclo-a");
        colecta.setPadreId("padre-beneficiario");
        colecta.setRecaudadorId("recaudador");
        colecta.setMontoIndividualPesos(500);
        colecta.setMontoTotalObjetivo(1000);
        colecta.setEstadoColecta("en_recaudacion");

        when(colectas.findById("colecta-1")).thenReturn(Optional.of(colecta));
        when(colectas.save(any(Colecta.class))).thenAnswer(i -> i.getArgument(0));
        when(participantes.findByEmail("recaudador@test.com"))
                .thenReturn(Optional.of(participante("recaudador", "recaudador@test.com")));
        when(participantes.findByEmail("otro@test.com"))
                .thenReturn(Optional.of(participante("otro", "otro@test.com")));
        when(participantes.findByEmail("ajeno@test.com"))
                .thenReturn(Optional.of(participante("ajeno", "ajeno@test.com")));

        when(membresias.findByGrupoIdAndParticipanteId("grupo-a", "recaudador"))
                .thenReturn(Optional.of(membresia("recaudador", true)));
        when(membresias.findByGrupoIdAndParticipanteId("grupo-a", "otro"))
                .thenReturn(Optional.of(membresia("otro", true)));
        when(membresias.findByGrupoIdAndActivoTrue("grupo-a"))
                .thenReturn(List.of(
                        membresia("recaudador", true),
                        membresia("otro", true)));
    }

    @Test
    void exigeQueLaColectaPertenezcaAlGrupoYAlCiclo() {
        assertThatThrownBy(() -> service.obtenerAportesGrupo(
                "grupo-b", "ciclo-a", "colecta-1", "recaudador@test.com"))
                .satisfies(error -> assertThat(((ResponseStatusException) error)
                        .getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND));
    }

    @Test
    void rechazaUnaCuentaQueNoTieneMembresiaActiva() {
        assertThatThrownBy(() -> service.obtenerAportesGrupo(
                "grupo-a", "ciclo-a", "colecta-1", "ajeno@test.com"))
                .satisfies(error -> assertThat(((ResponseStatusException) error)
                        .getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN));
    }

    @Test
    void elRecaudadorVeTodosYElParticipanteSoloSuAporte() {
        List<Aporte> todos = service.obtenerAportesGrupo(
                "grupo-a", "ciclo-a", "colecta-1", "recaudador@test.com");
        assertThat(todos).extracting(Aporte::getPadreId)
                .containsExactlyInAnyOrder("recaudador", "otro");

        List<Aporte> propios = service.obtenerAportesGrupo(
                "grupo-a", "ciclo-a", "colecta-1", "otro@test.com");
        assertThat(propios).extracting(Aporte::getPadreId)
                .containsExactly("otro");
    }

    @Test
    void permiteRegistrarPagoSoloAlRecaudadorDespuesDelCongelamiento() {
        service.obtenerAportesGrupo(
                "grupo-a", "ciclo-a", "colecta-1", "recaudador@test.com");

        Aporte pago = service.actualizarGrupo(
                "grupo-a", "ciclo-a", "colecta-1", "otro",
                new CambioAporte(null, true), "recaudador@test.com");

        assertThat(pago.isPagado()).isTrue();
        assertThat(pago.getMontoPagado()).isEqualTo(500);

        assertThatThrownBy(() -> service.actualizarGrupo(
                "grupo-a", "ciclo-a", "colecta-1", "otro",
                new CambioAporte(null, true), "otro@test.com"))
                .satisfies(error -> assertThat(((ResponseStatusException) error)
                        .getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN));
    }

    private static Participante participante(String id, String email) {
        Participante participante = new Participante();
        participante.setId(id);
        participante.setEmail(email);
        participante.setActivo(true);
        return participante;
    }

    private static MembresiaGrupo membresia(String participanteId, boolean activa) {
        MembresiaGrupo membresia = new MembresiaGrupo();
        membresia.setGrupoId("grupo-a");
        membresia.setParticipanteId(participanteId);
        membresia.setActivo(activa);
        return membresia;
    }
}
