package com.colectaapp.backend.grupos;

import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Data
@NoArgsConstructor
@Document(collection = "solicitudes_grupo")
@CompoundIndex(
        name = "grupo_participante_solicitud_pendiente_unique",
        def = "{'grupoId': 1, 'participanteId': 1, 'estado': 1}",
        unique = true,
        partialFilter = "{'estado': 'PENDIENTE'}"
)
public class SolicitudGrupo {

    public static final String CAMBIO_HIJOS = "CAMBIO_HIJOS";
    public static final String BAJA = "BAJA";
    public static final String PENDIENTE = "PENDIENTE";
    public static final String APROBADA = "APROBADA";
    public static final String RECHAZADA = "RECHAZADA";

    @Id
    private String id;

    private String grupoId;
    private String participanteId;
    private String tipo;
    private List<String> hijosIds = new ArrayList<>();
    private String estado = PENDIENTE;
    private Instant fechaSolicitud = Instant.now();
    private String resueltaPor;
    private Instant fechaResolucion;
}
