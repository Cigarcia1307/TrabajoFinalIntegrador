package com.colectaapp.backend.colectas;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class AsignacionRecaudadorServiceTest {

    private final AsignacionRecaudadorService service =
            new AsignacionRecaudadorService();

    @Test
    void primeraColectaRecaudaAdministrador() {

        String resultado = service.asignarRecaudador(
                0, List.of("padre1", "padre2"), "admin"
        );

        assertEquals("admin", resultado);
    }

    @Test
    void administradorNoRecaudaParaSuPropioHijo() {

        String resultado = service.asignarRecaudador(
                0, List.of("admin", "padre2"), "admin"
        );

        assertEquals("padre2", resultado);
    }

    @Test
    void segundaColectaRecaudaPadreAnterior() {

        String resultado = service.asignarRecaudador(
                1, List.of("padre1", "padre2"), "admin"
        );

        assertEquals("padre1", resultado);
    }

    @Test
    void hermanosConsecutivosMantienenRecaudador() {

        String resultado = service.asignarRecaudador(
                1, List.of("padre1", "padre1", "padre2"), "admin"
        );

        assertEquals("admin", resultado);
    }

    @Test
    void tresHermanosConsecutivosMantienenRecaudador() {

        String resultado = service.asignarRecaudador(
                2, List.of("padre1", "padre1", "padre1", "padre2"),
                "admin"
        );

        assertEquals("admin", resultado);
    }

    @Test
    void hermanosDelAdministradorRecaudanConOtraFamilia() {

        String resultado = service.asignarRecaudador(
                1, List.of("admin", "admin", "padre2"), "admin"
        );

        assertEquals("padre2", resultado);
    }

    @Test
    void hermanosConsecutivosEnMitadDeLaRueda() {

        String resultado = service.asignarRecaudador(
                2, List.of("padre1", "padre2", "padre2"), "admin"
        );

        assertEquals("padre1", resultado);
    }

    @Test
    void noHayOtraFamiliaDisponibleParaRecaudar() {

        assertThrows(
                IllegalArgumentException.class,
                () -> service.asignarRecaudador(
                        0, List.of("admin", "admin"), "admin"
                )
        );
    }
}