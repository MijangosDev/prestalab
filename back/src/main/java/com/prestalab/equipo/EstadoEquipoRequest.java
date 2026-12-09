package com.prestalab.equipo;

import jakarta.validation.constraints.NotNull;

/** Cambio rápido de estado: DISPONIBLE, MANTENIMIENTO o BAJA. */
public record EstadoEquipoRequest(
        @NotNull(message = "Elige el estado")
        EstadoEquipo estado) {
}
