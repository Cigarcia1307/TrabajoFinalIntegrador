package com.colectaapp.backend.colectas;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDate;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "ciclos_lectivos")
public class CicloLectivo {

    @Id
    private String id;

    private String grupoId;

    private LocalDate fechaInicio;

    private LocalDate fechaFin;

    private int anio;

    private boolean activo = true;

    // Constructor compatible con la implementación anterior.
    public CicloLectivo(String id, int anio, boolean activo) {
        this.id = id;
        this.anio = anio;
        this.activo = activo;
    }
}