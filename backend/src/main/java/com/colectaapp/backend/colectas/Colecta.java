package com.colectaapp.backend.colectas;

import com.colectaapp.backend.aportes.Aporte;
import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;
import org.springframework.data.mongodb.core.index.CompoundIndex;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "colecta_cumpleanos")
@CompoundIndex(
        name = "grupo_ciclo_beneficiario_unique",
        def = "{'grupo_id': 1, 'ciclo_lectivo_id': 1, 'beneficiario_id': 1}",
        unique = true,
        partialFilter = "{'grupo_id': {'$type': 'string'}, "
                + "'ciclo_lectivo_id': {'$type': 'string'}, "
                + "'beneficiario_id': {'$type': 'string'}}"
)
public class Colecta {

    @Id
    private String id;

    @Field("grupo_id")
    private String grupoId;

    @Field("ciclo_lectivo_id")
    private String cicloLectivoId;

    @Field("beneficiario_id")
    private String beneficiarioId;

    @Field("ciclo_lectivo")
    private int cicloLectivo;

    @Field("fecha_cumpleanos")
    private LocalDate fechaCumpleanos;

    @Field("monto_individual_pesos")
    private double montoIndividualPesos;

    @Field("precio_referencia")
    private Double precioReferencia;

    @Field("monto_total_objetivo")
    private double montoTotalObjetivo;

    @Field("estado_colecta")
    private String estadoColecta;

    private boolean activo;

    @Field("beneficiario_nombre")
    private String beneficiarioNombre;

    @Field("es_primera_voluntaria")
    private boolean esPrimeraVoluntaria;

    @Field("indice_referencia")
    private String indiceReferencia;

    @Field("orden_en_la_rueda")
    private int ordenEnLaRueda;

    @Field("padre_id")
    private String padreId;

    @Field("recaudador_id")
    private String recaudadorId;

    @Field("cantidad_unidades")
    private Double cantidadUnidades;

    @JsonIgnore
    private List<Aporte> aportes = new ArrayList<>();
}