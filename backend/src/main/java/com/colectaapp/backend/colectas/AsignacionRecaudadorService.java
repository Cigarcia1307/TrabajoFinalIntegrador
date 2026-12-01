package com.colectaapp.backend.colectas;

import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class AsignacionRecaudadorService {

    public String asignarRecaudador(
            int posicionColecta,
            List<String> padresBeneficiariosIds,
            String primerRecaudadorId) {

        String padreBeneficiarioId =
                padresBeneficiariosIds.get(posicionColecta);

        // Primera colecta.
        if (posicionColecta == 0) {

            if (!padreBeneficiarioId.equals(primerRecaudadorId)) {
                return primerRecaudadorId;
            }

            // Si corresponde a su propio hijo,
            // buscamos al siguiente padre de otra familia.
            return padresBeneficiariosIds.stream()
                    .filter(id -> !id.equals(padreBeneficiarioId))
                    .findFirst()
                    .orElseThrow(() -> new IllegalArgumentException(
                            "Se necesitan al menos dos familias."
                    ));
        }

        // Desde la segunda colecta, recauda el padre anterior.
        String padreAnteriorId =
                padresBeneficiariosIds.get(posicionColecta - 1);

        if (!padreBeneficiarioId.equals(padreAnteriorId)) {
            return padreAnteriorId;
        }

        // Si son hermanos consecutivos,
        // conservamos el recaudador de la colecta anterior.
        return asignarRecaudador(
                posicionColecta - 1,
                padresBeneficiariosIds,
                primerRecaudadorId
        );
    }
}