package com.prestalab.categoria;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CategoriaRequest(
        @NotBlank(message = "Escribe el nombre")
        @Size(max = 80, message = "Máximo 80 caracteres")
        String nombre,

        @Size(max = 255, message = "Máximo 255 caracteres")
        String descripcion,

        /** Opcional: si no se envía, queda activa (al crear) o no cambia (al editar). */
        Boolean activo) {
}
