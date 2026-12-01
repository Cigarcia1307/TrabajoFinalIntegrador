package com.colectaapp.backend.indices.votacion;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;
import org.springframework.data.mongodb.core.index.CompoundIndex;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "votacion_indice")
@CompoundIndex(
        name = "grupo_ciclo_votacion_unique",
        def = "{'grupo_id': 1, 'ciclo_lectivo_id': 1}",
        unique = true,
        partialFilter = "{'grupo_id': {'$type': 'string'}, "
                + "'ciclo_lectivo_id': {'$type': 'string'}}"
)
public class VotacionIndice {

    public static final String ABIERTA = "abierta";
    public static final String CERRADA = "cerrada";
    public static final String PENDIENTE_DESEMPATE =
            "pendiente_desempate";

    @Id
    private String id;

    @Field("grupo_id")
    private String grupoId;

    @Field("ciclo_lectivo_id")
    private String cicloLectivoId;

    // Campo conservado temporalmente por compatibilidad.
    @Field("ciclo_lectivo")
    private int cicloLectivo;

    private String estado;

    @Field("creada_por")
    private String creadaPor;

    @Field("fecha_apertura")
    private LocalDate fechaApertura;

    @Field("fecha_vencimiento")
    private Instant fechaVencimiento;

    @Field("fecha_cierre")
    private LocalDate fechaCierre;

    private List<Opcion> opciones = new ArrayList<>();

    private List<Voto> votos = new ArrayList<>();

    @Field("indice_elegido")
    private String indiceElegido;

    @Field("cantidad_unidades")
    private Double cantidadUnidades;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Opcion {

        private String indice;

        @Field("cantidad_unidades")
        private double cantidadUnidades;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Voto {

        @Field("padre_id")
        private String padreId;

        private String indice;

        private LocalDate fecha;
    }
}