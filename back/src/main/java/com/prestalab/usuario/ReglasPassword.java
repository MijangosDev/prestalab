package com.prestalab.usuario;

/** Reglas de contraseña compartidas por los formularios. */
final class ReglasPassword {

    static final int MINIMO = 8;
    static final int MAXIMO = 72; // BCrypt solo usa los primeros 72 bytes
    static final String PATRON = "^(?=.*[A-Za-z])(?=.*\\d).+$";
    static final String MENSAJE_PATRON = "Debe incluir letras y números";
    static final String MENSAJE_LONGITUD = "Debe tener entre 8 y 72 caracteres";

    private ReglasPassword() {
    }
}
