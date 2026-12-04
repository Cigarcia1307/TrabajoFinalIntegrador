package com.colectaapp.backend.colectas;

import com.colectaapp.backend.participantes.Beneficiario;
import com.colectaapp.backend.participantes.Participante;
import com.colectaapp.backend.participantes.ParticipanteRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Armar la rueda del año y su vista previa (pruebas unitarias, sin MongoDB). */
class ColectaServiceTest {

    private static final int ANIO = 2027;

    private ColectaRepository colectaRepository;
    private CicloLectivoRepository cicloRepository;
    private ParticipanteRepository participanteRepository;
    private PostulacionVoluntarioRepository postulacionRepository;
    private ColectaService service;

    private Participante juan;
    private Participante maria;
    private Participante carlos;

    @BeforeEach
    void preparar() {
        colectaRepository = mock(ColectaRepository.class);
        cicloRepository = mock(CicloLectivoRepository.class);
        participanteRepository = mock(ParticipanteRepository.class);
        postulacionRepository = mock(PostulacionVoluntarioRepository.class);
        service = new ColectaService(colectaRepository, cicloRepository, participanteRepository,
                postulacionRepository, new AsignacionRecaudadorService());

        juan = familia("JUAN", "Juan", "Tomás", LocalDate.of(2015, 3, 20));
        maria = familia("MARIA", "María", "Sofía", LocalDate.of(2015, 6, 30));
        carlos = familia("CARLOS", "Carlos", "Valentina", LocalDate.of(2015, 9, 15));

        // Desordenados a propósito: la rueda se ordena por cumple.
        when(participanteRepository.findByActivoTrue()).thenReturn(List.of(carlos, juan, maria));
        when(participanteRepository.findAll()).thenReturn(List.of(carlos, juan, maria));
        when(colectaRepository.findByCicloLectivo(ANIO)).thenReturn(List.of());
        when(postulacionRepository.findByCicloLectivo(ANIO)).thenReturn(List.of(
                new PostulacionVoluntario("p1", ANIO, "MARIA", "TITULAR", null)));
        when(cicloRepository.findByAnio(ANIO)).thenReturn(Optional.of(new CicloLectivo("c", ANIO, true)));
    }

    @Test
    void laVistaPreviaUsaAlTitularYAplicaLaRotacionJusta() {
        var rueda = service.obtenerRueda(ANIO, null);

        assertThat(rueda.generada()).isFalse();
        assertThat(rueda.voluntarioId()).isEqualTo("MARIA");
        assertThat(rueda.colectas()).extracting(RuedaDtos.ColectaDeLaRueda::beneficiarioNombre)
                .containsExactly("Tomás", "Sofía", "Valentina");
        // MARIA recauda la primera; su turno natural (Valentina) pasa a CARLOS, el último cumple.
        assertThat(rueda.colectas()).extracting(RuedaDtos.ColectaDeLaRueda::recaudadorId)
                .containsExactly("MARIA", "JUAN", "CARLOS");
        assertThat(rueda.colectas().get(2).turnoCedido()).isTrue();
        verify(colectaRepository, never()).save(any());
    }

    @Test
    void laOrganizadoraPuedeElegirOtroVoluntarioEnLaVistaPrevia() {
        var rueda = service.obtenerRueda(ANIO, "JUAN");

        assertThat(rueda.colectas()).extracting(RuedaDtos.ColectaDeLaRueda::recaudadorId)
                .containsExactly("JUAN", "CARLOS", "MARIA");
    }

    @Test
    void armarLaRuedaGuardaUnaColectaPorCumpleEnOrden() {
        service.generarColectas(ANIO, "MARIA");

        ArgumentCaptor<Colecta> guardadas = ArgumentCaptor.forClass(Colecta.class);
        verify(colectaRepository, times(3)).save(guardadas.capture());
        assertThat(guardadas.getAllValues()).extracting(Colecta::getRecaudadorId)
                .containsExactly("MARIA", "JUAN", "CARLOS");
        assertThat(guardadas.getAllValues().get(0).isEsPrimeraVoluntaria()).isTrue();
        assertThat(guardadas.getAllValues().get(0).getFechaCumpleanos()).isEqualTo(LocalDate.of(ANIO, 3, 20));
    }

    @Test
    void noSePuedeArmarSinElegirVoluntario() {
        assertThatThrownBy(() -> service.generarColectas(ANIO, "NADIE"))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(e -> assertThat(((ResponseStatusException) e).getStatusCode())
                        .isEqualTo(HttpStatus.BAD_REQUEST));
        verify(colectaRepository, never()).save(any());
    }

    @Test
    void noSePuedeArmarDosVeces() {
        when(colectaRepository.existsByCicloLectivo(ANIO)).thenReturn(true);

        assertThatThrownBy(() -> service.generarColectas(ANIO, "MARIA"))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(e -> assertThat(((ResponseStatusException) e).getStatusCode())
                        .isEqualTo(HttpStatus.CONFLICT));
        verify(colectaRepository, never()).save(any());
    }

    private static Participante familia(String id, String nombre, String hijo, LocalDate nacimiento) {
        Participante p = new Participante();
        p.setId(id);
        p.setNombre(nombre);
        p.setApellido("Prueba");
        p.setHijos(new java.util.ArrayList<>(List.of(new Beneficiario(hijo, nacimiento))));
        return p;
    }
}
