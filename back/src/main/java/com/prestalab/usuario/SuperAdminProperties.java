package com.prestalab.usuario;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** Datos del SuperAdmin inicial: app.superadmin.* (SUPERADMIN_NOMBRE, _CORREO, _PASSWORD). */
@ConfigurationProperties(prefix = "app.superadmin")
public record SuperAdminProperties(String nombre, String correo, String password) {
}
