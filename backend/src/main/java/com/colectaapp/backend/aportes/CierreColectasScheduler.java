package com.colectaapp.backend.aportes;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.ZoneId;

/**
 * Cierra las colectas que corresponde (todos pagaron, o pasaron 30 días del cumple).
 * Corre todas las noches y una vez al arrancar, por si el servidor estuvo apagado.
 */
@Component
public class CierreColectasScheduler {

    private static final Logger log = LoggerFactory.getLogger(CierreColectasScheduler.class);
    private static final ZoneId ZONA = ZoneId.of("America/Argentina/Buenos_Aires");

    private final AporteService aporteService;

    public CierreColectasScheduler(AporteService aporteService) {
        this.aporteService = aporteService;
    }

    @Scheduled(cron = "0 15 0 * * *", zone = "America/Argentina/Buenos_Aires")
    public void cerrarCadaNoche() {
        cerrar();
    }

    @EventListener(ApplicationReadyEvent.class)
    public void cerrarAlArrancar() {
        cerrar();
    }

    private void cerrar() {
        try {
            int cerradas = aporteService.cerrarColectasQueCorresponde(LocalDate.now(ZONA));
            if (cerradas > 0) {
                log.info("Se cerraron {} colecta(s).", cerradas);
            }
        } catch (RuntimeException e) {
            log.warn("No se pudieron cerrar las colectas: {}", e.getMessage());
        }
    }
}
