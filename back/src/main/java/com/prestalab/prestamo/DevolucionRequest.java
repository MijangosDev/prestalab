package com.prestalab.prestamo;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** El encargado indica cómo regresó cada equipo del préstamo. */
public record DevolucionRequest(
        @NotEmpty(message = "Indica el estado de cada equipo")
        List<@Valid @NotNull EquipoDevuelto> equipos,

        @Size(max = 500, message = "Máximo 500 caracteres")
        String observaciones) {

    public record EquipoDevuelto(
            @NotNull(message = "Falta el equipo") Long equipoId,
            @NotNull(message = "Indica cómo regresó") EstadoDevolucion estado) {
    }
}
