package com.prestalab.comun;

/** Limpieza de textos que llegan de los formularios. */
public final class Textos {

    private Textos() {
    }

    /** Quita espacios al inicio y al final, y deja uno solo entre palabras. */
    public static String limpio(String texto) {
        return texto == null ? null : texto.trim().replaceAll("\\s+", " ");
    }

    /** Como {@link #limpio(String)}, pero un texto vacío se vuelve null. */
    public static String limpioONull(String texto) {
        String t = limpio(texto);
        return t == null || t.isEmpty() ? null : t;
    }
}
