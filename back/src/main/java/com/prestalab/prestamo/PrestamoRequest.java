package com.prestalab.prestamo;

import java.time.Instant;
import java.util.Set;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Solicitud de préstamo del alumno o docente. */
public record PrestamoRequest(
        @NotEmpty(message = "Elige al menos un equipo")
        @Size(max = ReglasPrestamo.MAX_EQUIPOS, message = "Máximo 5 equipos por préstamo")
        Set<@NotNull Long> equipoIds,

        @NotNull(message = "Indica cuándo lo devolverás")
        @Future(message = "La fecha de devolución debe ser futura")
        Instant fechaDevolucionLimite,

        @Size(max = 255, message = "Máximo 255 caracteres")
        String motivo) {
}
