package com.prestalab.auth;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record LoginRequest(
        @NotBlank(message = "Escribe tu correo")
        @Email(message = "El correo no es válido")
        @Size(max = 120, message = "El correo es demasiado largo")
        String correo,

        @NotBlank(message = "Escribe tu contraseña")
        @Size(max = 100, message = "La contraseña es demasiado larga")
        String password) {
}
