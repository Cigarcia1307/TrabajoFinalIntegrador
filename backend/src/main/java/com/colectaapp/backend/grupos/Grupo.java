package com.colectaapp.backend.grupos;

import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Data
@NoArgsConstructor
@Document(collection = "grupos")
public class Grupo {

    @Id
    private String id;

    private String nombre;

    private String creadoPor;

    private Instant fechaCreacion = Instant.now();

    private boolean activo = true;
}