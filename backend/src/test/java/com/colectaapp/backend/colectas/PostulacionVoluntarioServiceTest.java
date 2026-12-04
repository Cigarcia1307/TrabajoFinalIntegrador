package com.colectaapp.backend.colectas;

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
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Bajarse como voluntario (pruebas unitarias, sin MongoDB). Titular: MARIA. Suplente: CARLOS. */
class PostulacionVoluntarioServiceTest {

    private static final int ANIO = 2027;

    private PostulacionVoluntarioRepository postulacionRepository;
    private ColectaService colectaService;
    private PostulacionVoluntarioService service;

    private PostulacionVoluntario titular;
    private PostulacionVoluntario suplente;

    @BeforeEach
    void preparar() {
        postulacionRepository = mock(PostulacionVoluntarioRepository.class);
        colectaService = mock(ColectaService.class);
        service = new PostulacionVoluntarioService(postulacionRepository,
                mock(ParticipanteRepository.class), mock(ColectaRepository.class), colectaService);

        titular = new PostulacionVoluntario("p1", ANIO, "MARIA", "TITULAR", null);
        suplente = new PostulacionVoluntario("p2", ANIO, "CARLOS", "SUPLENTE", null);
        when(postulacionRepository.findByCicloLectivo(ANIO)).thenReturn(List.of(titular, suplente));
        when(postulacionRepository.findByCicloLectivoAndParticipanteId(ANIO, "MARIA")).thenReturn(Optional.of(titular));
        when(postulacionRepository.findByCicloLectivoAndParticipanteId(ANIO, "CARLOS")).thenReturn(Optional.of(suplente));
        when(postulacionRepository.save(any())).thenAnswer(i -> i.getArgument(0));
    }

    @Test
    void siElTitularSeBajaAntesDeArmarLaRuedaElSuplentePasaATitular() {
        var nuevo = service.cancelar(ANIO, "MARIA");

        verify(postulacionRepository).delete(titular);
        assertThat(nuevo).contains(suplente);
        assertThat(suplente.getRol()).isEqualTo("TITULAR");
        verify(colectaService, never()).cambiarVoluntario(anyInt(), any());
    }

    @Test
    void conLaRuedaArmadaElPrimerCumplePasaAlSuplente() {
        when(colectaService.recaudadorDelPrimerCumple(ANIO)).thenReturn("MARIA");

        service.cancelar(ANIO, "MARIA");

        verify(colectaService).cambiarVoluntario(ANIO, "CARLOS");
    }

    @Test
    void siElSuplenteSeBajaElTitularSigueIgual() {
        when(colectaService.recaudadorDelPrimerCumple(ANIO)).thenReturn("MARIA");

        var nuevo = service.cancelar(ANIO, "CARLOS");

        verify(postulacionRepository).delete(suplente);
        assertThat(nuevo).isEmpty();
        assertThat(titular.getRol()).isEqualTo("TITULAR");
        verify(colectaService, never()).cambiarVoluntario(anyInt(), any());
    }

    @Test
    void sinSuplenteQueLoReemplaceNoSePuedeBajarSiRecaudaElPrimerCumple() {
        when(postulacionRepository.findByCicloLectivo(ANIO)).thenReturn(List.of(titular));
        when(colectaService.recaudadorDelPrimerCumple(ANIO)).thenReturn("MARIA");

        assertThatThrownBy(() -> service.cancelar(ANIO, "MARIA"))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(e -> assertThat(((ResponseStatusException) e).getStatusCode())
                        .isEqualTo(HttpStatus.CONFLICT));
        verify(postulacionRepository, never()).delete(any());
    }

    @Test
    void conCobrosYaNoSePuedeBajar() {
        when(colectaService.ruedaYaEmpezo(ANIO)).thenReturn(true);

        assertThatThrownBy(() -> service.cancelar(ANIO, "MARIA"))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(e -> assertThat(((ResponseStatusException) e).getStatusCode())
                        .isEqualTo(HttpStatus.CONFLICT));
        verify(postulacionRepository, never()).delete(any());
    }
}
