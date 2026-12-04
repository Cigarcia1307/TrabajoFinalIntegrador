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

    @Test
    void conLaRuedaArmadaSinCobrosSePuedePasarElPrimerCumpleAlSuplente() {
        when(colectaRepository.findByCicloLectivo(ANIO)).thenReturn(ruedaArmada("MARIA"));

        assertThat(service.obtenerRueda(ANIO, null).sePuedeCambiarVoluntario()).isTrue();

        service.cambiarVoluntario(ANIO, "JUAN");

        ArgumentCaptor<Colecta> guardadas = ArgumentCaptor.forClass(Colecta.class);
        verify(colectaRepository, times(3)).save(guardadas.capture());
        // Se recalcula con la rotación justa: JUAN recauda la primera, su turno pasa a CARLOS.
        assertThat(guardadas.getAllValues()).extracting(Colecta::getRecaudadorId)
                .containsExactly("JUAN", "CARLOS", "MARIA");
    }

    @Test
    void conCobrosRegistradosYaNoSePuedeCambiarElVoluntario() {
        List<Colecta> armada = ruedaArmada("MARIA");
        var pagado = com.colectaapp.backend.aportes.Aporte.nuevo("CARLOS");
        pagado.setPagado(true);
        armada.get(0).getAportes().add(pagado);
        when(colectaRepository.findByCicloLectivo(ANIO)).thenReturn(armada);

        assertThat(service.obtenerRueda(ANIO, null).sePuedeCambiarVoluntario()).isFalse();
        assertThatThrownBy(() -> service.cambiarVoluntario(ANIO, "JUAN"))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(e -> assertThat(((ResponseStatusException) e).getStatusCode())
                        .isEqualTo(HttpStatus.CONFLICT));
        verify(colectaRepository, never()).save(any());
    }

    /** La rueda de prueba ya armada: Tomás (JUAN), Sofía (MARIA), Valentina (CARLOS). */
    private static List<Colecta> ruedaArmada(String voluntario) {
        var asignacion = new AsignacionRecaudadorService()
                .asignarRecaudadores(List.of("JUAN", "MARIA", "CARLOS"), voluntario);
        String[][] datos = {{"Tomás", "JUAN", "2027-03-20"}, {"Sofía", "MARIA", "2027-06-30"},
                {"Valentina", "CARLOS", "2027-09-15"}};
        List<Colecta> colectas = new java.util.ArrayList<>();
        for (int i = 0; i < datos.length; i++) {
            Colecta c = new Colecta();
            c.setCicloLectivo(ANIO);
            c.setBeneficiarioNombre(datos[i][0]);
            c.setPadreId(datos[i][1]);
            c.setFechaCumpleanos(LocalDate.parse(datos[i][2]));
            c.setRecaudadorId(asignacion.recaudadores().get(i));
            c.setOrdenEnLaRueda(i + 1);
            c.setEsPrimeraVoluntaria(i == 0);
            c.setEstadoColecta("en_recaudacion");
            c.setActivo(true);
            colectas.add(c);
        }
        return colectas;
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
