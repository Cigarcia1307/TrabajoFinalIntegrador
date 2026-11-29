package com.colectaapp.backend.participantes;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.UUID;
import org.springframework.data.mongodb.core.mapping.Field;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class Beneficiario {

    private String id;

    private String nombre;

    @Field("fecha_nacimiento")
    private LocalDate fechaNacimiento;

    @Field("fecha_nacimiento_solicitada")
    private LocalDate fechaNacimientoSolicitada;

    public Beneficiario(String nombre, LocalDate fechaNacimiento) {
        this(nombre, fechaNacimiento, null);
    }

    public Beneficiario(String nombre, LocalDate fechaNacimiento,
                        LocalDate fechaNacimientoSolicitada) {
        this.nombre = nombre;
        this.fechaNacimiento = fechaNacimiento;
        this.fechaNacimientoSolicitada = fechaNacimientoSolicitada;
    }
}