package com.prestalab.seguridad;

import org.springframework.security.oauth2.jwt.Jwt;

import com.prestalab.usuario.Rol;

/** Utilidades para leer al usuario autenticado desde su token. */
public final class UsuarioActual {

    private UsuarioActual() {
    }

    /** El "sub" del token es el id del usuario. */
    public static Long id(Jwt jwt) {
        return Long.valueOf(jwt.getSubject());
    }

    public static Rol rol(Jwt jwt) {
        return Rol.valueOf(jwt.getClaimAsString(JwtConfig.CLAIM_ROL));
    }

    public static boolean esSuperAdmin(Jwt jwt) {
        return rol(jwt) == Rol.SUPERADMIN;
    }
}
