package com.colectaapp.backend.participantes;

import com.colectaapp.backend.auth.Rol;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.util.ArrayList;
import java.util.List;

@Data
@NoArgsConstructor
@Document(collection = "padres")
public class Participante {

    @Id
    private String id;

    private String nombre;
    private String apellido;
    private String email;
    private String telefono;
    private String cbuAlias;

    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private String password;

    private Rol rol = Rol.PARTICIPANTE;

    private boolean activo = true;

    private List<Beneficiario> hijos = new ArrayList<>();
}