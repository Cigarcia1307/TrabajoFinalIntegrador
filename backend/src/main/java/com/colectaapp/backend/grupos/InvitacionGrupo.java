package com.colectaapp.backend.grupos;

import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Data
@NoArgsConstructor
@Document(collection = "invitaciones_grupo")
@CompoundIndex(
        name = "grupo_invitacion_activa_unique",
        def = "{'grupoId': 1}",
        unique = true,
        partialFilter = "{'activa': true}"
)
public class InvitacionGrupo {

    @Id
    private String id;

    private String grupoId;

    @JsonIgnore
    @Indexed(unique = true)
    private String codigoHash;

    private String creadaPor;

    private Instant fechaCreacion = Instant.now();

    private Instant fechaExpiracion;

    private Instant fechaRevocacion;

    private boolean activa = true;
}