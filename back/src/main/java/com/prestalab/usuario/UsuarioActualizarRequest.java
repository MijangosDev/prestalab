package com.prestalab.usuario;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record UsuarioActualizarRequest(
        @NotBlank(message = "Escribe el nombre")
        @Size(max = 120, message = "Máximo 120 caracteres")
        String nombre,

        @NotBlank(message = "Escribe el correo")
        @Email(message = "El correo no es válido")
        @Size(max = 120, message = "Máximo 120 caracteres")
        String correo,

        @Size(max = 30, message = "Máximo 30 caracteres")
        @Pattern(regexp = "^[A-Za-z0-9-]*$", message = "Solo letras, números y guiones")
        String matricula,

        @NotNull(message = "Elige un rol")
        Rol rol,

        @NotNull(message = "Indica si está activo")
        Boolean activo) {
}
