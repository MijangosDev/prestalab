package com.prestalab.equipo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record EquipoRequest(
        @NotBlank(message = "Escribe el número de inventario")
        @Size(max = 40, message = "Máximo 40 caracteres")
        @Pattern(regexp = "^[A-Za-z0-9._/-]+$", message = "Solo letras, números y . _ / -")
        String numeroInventario,

        @NotBlank(message = "Escribe el nombre")
        @Size(max = 120, message = "Máximo 120 caracteres")
        String nombre,

        @Size(max = 500, message = "Máximo 500 caracteres")
        String descripcion,

        @NotNull(message = "Elige una categoría")
        Long categoriaId,

        @NotNull(message = "Elige un laboratorio")
        Long laboratorioId,

        /** Opcional: DISPONIBLE, MANTENIMIENTO o BAJA. PRESTADO solo lo pone el flujo de préstamos. */
        EstadoEquipo estado) {
}
