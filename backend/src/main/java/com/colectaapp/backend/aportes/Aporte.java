package com.colectaapp.backend.aportes;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.mongodb.core.mapping.Field;
import org.springframework.data.mongodb.core.mapping.FieldType;

/**
 * Entrada del array `aportes` embebido en cada documento de `colecta_cumpleanos` (Módulo 6).
 * No es una colección propia: vive adentro de la colecta (ver database/esquema_base_datos.md, 2.2).
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Aporte {

    /** Quién debe aportar. En la base es un ObjectId (ref → padres). */
    @Field(value = "padre_id", targetType = FieldType.OBJECT_ID)
    private String padreId;

    /** true: participa · false: decidió no participar · null: todavía no respondió. */
    private Boolean participa;

    @Field("monto_pagado")
    private double montoPagado;

    /** "2026-10-08", o null si no pagó. Texto, igual que en los datos ya cargados. */
    @Field("fecha_pago")
    private String fechaPago;

    private boolean pagado;

    /** "2026-11-23": cuándo la familia avisó que transfirió (null si no avisó). */
    @Field("transferencia_informada_el")
    private String transferenciaInformadaEl;

    /** Número de operación que informó la familia (opcional). */
    @Field("numero_operacion")
    private String numeroOperacion;

    /** "2026-11-25": cuándo la organización anuló un pago confirmado (null si nunca). */
    @Field("pago_anulado_el")
    private String pagoAnuladoEl;

    /** Constructor con los datos básicos (sin aviso de transferencia ni anulación). */
    public Aporte(String padreId, Boolean participa, double montoPagado, String fechaPago, boolean pagado) {
        this.padreId = padreId;
        this.participa = participa;
        this.montoPagado = montoPagado;
        this.fechaPago = fechaPago;
        this.pagado = pagado;
    }

    /** Aporte nuevo de un participante: todavía no respondió ni pagó. */
    public static Aporte nuevo(String padreId) {
        Aporte aporte = new Aporte();
        aporte.setPadreId(padreId);
        return aporte;
    }
}
