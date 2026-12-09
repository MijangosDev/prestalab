package com.prestalab.comun;

/** Los datos son válidos en forma pero no tienen sentido para la operación (400). */
public class SolicitudInvalidaException extends RuntimeException {

    public SolicitudInvalidaException(String mensaje) {
        super(mensaje);
    }
}
