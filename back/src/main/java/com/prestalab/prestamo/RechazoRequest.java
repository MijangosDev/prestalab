package com.prestalab.prestamo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RechazoRequest(
        @NotBlank(message = "Escribe el motivo del rechazo")
        @Size(max = 500, message = "Máximo 500 caracteres")
        String motivo) {
}
