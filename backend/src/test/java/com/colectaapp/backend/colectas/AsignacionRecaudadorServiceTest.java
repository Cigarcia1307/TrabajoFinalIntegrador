package com.colectaapp.backend.colectas;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Quién recauda cada colecta. Rueda de ejemplo, ordenada por cumple:
 * TOMAS (familia JUAN), SOFIA (MARIA), VALENTINA (CARLOS), MARTINA (LAURA).
 */
class AsignacionRecaudadorServiceTest {

    private final AsignacionRecaudadorService service = new AsignacionRecaudadorService();

    private static final List<String> PADRES = List.of("JUAN", "MARIA", "CARLOS", "LAURA");

    @Test
    void cadaColectaLaRecaudaLaFamiliaDelCumpleAnteriorYLaPrimeraElVoluntario() {
        // El voluntario no tiene hijos en la rueda: no hay turno que ceder.
        var asignacion = service.asignarRecaudadores(PADRES, "ORGANIZADORA");

        assertThat(asignacion.recaudadores()).containsExactly("ORGANIZADORA", "JUAN", "MARIA", "CARLOS");
        assertThat(asignacion.turnoCedido()).isEqualTo(-1);
    }

    @Test
    void elTurnoNaturalDelVoluntarioPasaALaFamiliaDelUltimoCumple() {
        // MARIA es voluntaria: recauda la primera. Su turno natural (VALENTINA) pasa a LAURA,
        // que si no, no recaudaría en todo el año.
        var asignacion = service.asignarRecaudadores(PADRES, "MARIA");

        assertThat(asignacion.recaudadores()).containsExactly("MARIA", "JUAN", "LAURA", "CARLOS");
        assertThat(asignacion.turnoCedido()).isEqualTo(2);
    }

    @Test
    void nadieRecaudaDosVecesSiElVoluntarioTieneHijoEnLaRueda() {
        for (String voluntario : PADRES) {
            var recaudadores = service.asignarRecaudadores(PADRES, voluntario).recaudadores();
            assertThat(recaudadores).doesNotHaveDuplicates();
        }
    }

    @Test
    void siElVoluntarioEsLaFamiliaDelUltimoCumpleNoCedeNada() {
        var asignacion = service.asignarRecaudadores(PADRES, "LAURA");

        assertThat(asignacion.recaudadores()).containsExactly("LAURA", "JUAN", "MARIA", "CARLOS");
        assertThat(asignacion.turnoCedido()).isEqualTo(-1);
    }

    @Test
    void ruedaVaciaNoAsignaNada() {
        var asignacion = service.asignarRecaudadores(List.of(), "MARIA");

        assertThat(asignacion.recaudadores()).isEmpty();
    }
}
