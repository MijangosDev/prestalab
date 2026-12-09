package com.prestalab.laboratorio;

import java.util.Set;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record LaboratorioRequest(
        @NotBlank(message = "Escribe el nombre")
        @Size(max = 100, message = "Máximo 100 caracteres")
        String nombre,

        @NotBlank(message = "Escribe el edificio")
        @Size(max = 60, message = "Máximo 60 caracteres")
        String edificio,

        @Size(max = 150, message = "Máximo 150 caracteres")
        String ubicacion,

        Boolean activo,

        /** Ids de usuarios con rol ENCARGADO. Vacío o ausente = sin encargados. */
        @Size(max = 20, message = "Máximo 20 encargados")
        Set<Long> encargadoIds) {
}
