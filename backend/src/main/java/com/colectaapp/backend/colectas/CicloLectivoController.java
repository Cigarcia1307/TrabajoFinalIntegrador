package com.colectaapp.backend.colectas;

import com.colectaapp.backend.colectas.RuedaDtos.RuedaResponse;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Ciclos lectivos y la rueda del año.
 * Ver y armar la rueda es solo para la organizadora (SecurityConfig).
 */
@RestController
@RequestMapping("/api/ciclos")
public class CicloLectivoController {

    private final CicloLectivoRepository cicloLectivoRepository;
    private final ColectaService colectaService;

    public CicloLectivoController(
            CicloLectivoRepository cicloLectivoRepository,
            ColectaService colectaService) {

        this.cicloLectivoRepository = cicloLectivoRepository;
        this.colectaService = colectaService;
    }

    @GetMapping
    public List<CicloLectivo> listar() {
        return cicloLectivoRepository.findAll();
    }

    /**
     * La rueda del año: la real si ya está armada, o una vista previa.
     * voluntarioId (opcional): quién recauda el primer cumple en la vista previa;
     * si no se manda, se usa el voluntario titular.
     */
    @GetMapping("/{anio}/rueda")
    public RuedaResponse obtenerRueda(
            @PathVariable int anio,
            @RequestParam(required = false) String voluntarioId) {

        return colectaService.obtenerRueda(anio, voluntarioId);
    }

    /** Cambia quién recauda el primer cumple, con la rueda ya armada y sin cobros todavía. */
    @PutMapping("/{anio}/rueda/voluntario")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void cambiarVoluntario(
            @PathVariable int anio,
            @RequestParam String participanteId) {

        colectaService.cambiarVoluntario(anio, participanteId);
    }

    /** Arma la rueda del año. Solo una vez por ciclo. */
    @PostMapping("/{anio}")
    @ResponseStatus(HttpStatus.CREATED)
    public void crearCiclo(
            @PathVariable int anio,
            @RequestParam String primerVoluntarioId) {

        colectaService.generarColectas(anio, primerVoluntarioId);
    }
}
