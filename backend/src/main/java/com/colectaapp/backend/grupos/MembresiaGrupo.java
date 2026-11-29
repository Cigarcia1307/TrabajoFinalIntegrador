package com.colectaapp.backend.grupos;

import com.colectaapp.backend.auth.Rol;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.index.CompoundIndex;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Data
@NoArgsConstructor
@Document(collection = "membresias_grupo")
@CompoundIndex(
        name = "grupo_participante_unique",
        def = "{'grupoId': 1, 'participanteId': 1}",
        unique = true
)
public class MembresiaGrupo {

    @Id
    private String id;

    private String grupoId;
    private String participanteId;

    private Rol rol = Rol.PARTICIPANTE;

    private boolean activo = true;

    private Instant fechaIngreso = Instant.now();

    private List<String> hijosIds = new ArrayList<>();
}