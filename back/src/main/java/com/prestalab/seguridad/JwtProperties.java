package com.prestalab.seguridad;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Configuración del token: app.jwt.* en application.properties. */
@Validated
@ConfigurationProperties(prefix = "app.jwt")
public record JwtProperties(
        @NotBlank(message = "Falta JWT_SECRET")
        @Size(min = 32, message = "JWT_SECRET debe tener al menos 32 caracteres")
        String secreto,

        @Min(5)
        long expiracionMinutos) {
}
