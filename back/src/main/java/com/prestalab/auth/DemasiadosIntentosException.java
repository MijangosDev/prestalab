package com.prestalab.auth;

/** Login bloqueado temporalmente por intentos fallidos (429). */
public class DemasiadosIntentosException extends RuntimeException {

    public DemasiadosIntentosException(String mensaje) {
        super(mensaje);
    }
}
