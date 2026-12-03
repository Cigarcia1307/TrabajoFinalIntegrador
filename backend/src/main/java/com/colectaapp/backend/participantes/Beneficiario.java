package com.colectaapp.backend.participantes;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import org.springframework.data.mongodb.core.mapping.Field;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class Beneficiario {

    private String nombre;

    @Field("fecha_nacimiento")
    private LocalDate fechaNacimiento;

    @Field("fecha_nacimiento_solicitada")
    private LocalDate fechaNacimientoSolicitada;

    /**
     * Cómo terminó el último pedido de cambio de fecha: "APROBADA" o "RECHAZADA".
     * Sirve para avisarle a la familia; queda en null cuando ya lo vio o cuando hace un pedido nuevo.
     */
    @Field("resultado_ultima_solicitud")
    private String resultadoUltimaSolicitud;

    /** La fecha que se había pedido en ese último pedido (para mostrarla en el aviso). */
    @Field("fecha_ultima_solicitud")
    private LocalDate fechaUltimaSolicitud;

    public Beneficiario(String nombre, LocalDate fechaNacimiento) {
        this.nombre = nombre;
        this.fechaNacimiento = fechaNacimiento;
    }

}