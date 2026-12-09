package com.prestalab.usuario;

import java.time.Instant;

/** Usuario visto por el SuperAdmin (sin contraseña). */
public record UsuarioDetalle(Long id, String nombre, String correo, String matricula, Rol rol,
        boolean activo, Instant creadoEn) {

    public static UsuarioDetalle de(Usuario u) {
        return new UsuarioDetalle(u.getId(), u.getNombre(), u.getCorreo(), u.getMatricula(), u.getRol(),
                u.isActivo(), u.getCreadoEn());
    }
}
