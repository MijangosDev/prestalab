package com.prestalab.seguridad;

import org.springframework.security.oauth2.jwt.Jwt;

/** Utilidades para leer al usuario autenticado desde su token. */
public final class UsuarioActual {

    private UsuarioActual() {
    }

    /** El "sub" del token es el id del usuario. */
    public static Long id(Jwt jwt) {
        return Long.valueOf(jwt.getSubject());
    }
}
