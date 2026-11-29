package com.colectaapp.backend.participantes;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/cuenta")
public class CuentaController {

    private final ParticipanteRepository repository;
    private final ParticipanteService service;

    public CuentaController(
            ParticipanteRepository repository,
            ParticipanteService service) {

        this.repository = repository;
        this.service = service;
    }

    @GetMapping
    public Participante obtenerMiCuenta(
            @AuthenticationPrincipal Jwt jwt) {

        return obtenerParticipante(jwt);
    }

    @PutMapping
    public Participante actualizarMiCuenta(
            @Valid @RequestBody ActualizarCuentaRequest request,
            @AuthenticationPrincipal Jwt jwt) {

        Participante participante = obtenerParticipante(jwt);

        participante.setNombre(request.nombre().trim());
        participante.setApellido(request.apellido().trim());
        participante.setTelefono(request.telefono());
        participante.setCbuAlias(request.cbuAlias());

        return repository.save(participante);
    }

    @PostMapping("/beneficiarios")
    @ResponseStatus(HttpStatus.CREATED)
    public Participante agregarMiBeneficiario(
            @Valid @RequestBody BeneficiarioRequest request,
            @AuthenticationPrincipal Jwt jwt) {

        Participante participante = obtenerParticipante(jwt);

        Beneficiario beneficiario = new Beneficiario(
                request.nombre().trim(),
                request.fechaNacimiento());

        return service.agregarBeneficiario(
                participante.getId(),
                beneficiario,
                participante.getEmail());
    }

    private Participante obtenerParticipante(Jwt jwt) {

        if (jwt == null) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Debés iniciar sesión");
        }

        return repository.findByEmail(jwt.getSubject())
                .filter(Participante::isActivo)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "La cuenta no existe o está inactiva"));
    }

    public record ActualizarCuentaRequest(
            @NotBlank String nombre,
            @NotBlank String apellido,
            String telefono,
            String cbuAlias
    ) {}

    public record BeneficiarioRequest(
            @NotBlank String nombre,
            @NotNull @PastOrPresent LocalDate fechaNacimiento
    ) {}
}
