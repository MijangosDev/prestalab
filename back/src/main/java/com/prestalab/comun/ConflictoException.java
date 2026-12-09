package com.prestalab.comun;

/** La operación choca con el estado actual: duplicados, transiciones no permitidas... (409). */
public class ConflictoException extends RuntimeException {

    public ConflictoException(String mensaje) {
        super(mensaje);
    }
}
