package com.prestalab.usuario;

/** Datos públicos de un usuario (nunca incluye la contraseña). */
public record UsuarioResumen(Long id, String nombre, String correo, String matricula, Rol rol) {

    public static UsuarioResumen de(Usuario u) {
        return new UsuarioResumen(u.getId(), u.getNombre(), u.getCorreo(), u.getMatricula(), u.getRol());
    }
}
