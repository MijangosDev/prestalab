package com.prestalab.sancion;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Sanción ligada a un préstamo; se aplica a su solicitante. */
public record SancionRequest(
        @NotNull(message = "Indica el préstamo")
        Long prestamoId,

        @NotNull(message = "Elige el tipo de sanción")
        TipoSancion tipo,

        @NotBlank(message = "Describe el motivo")
        @Size(max = 500, message = "Máximo 500 caracteres")
        String motivo,

        @NotNull(message = "Indica los días de sanción")
        @Min(value = 1, message = "Mínimo 1 día")
        @Max(value = 90, message = "Máximo 90 días")
        Integer dias) {
}
