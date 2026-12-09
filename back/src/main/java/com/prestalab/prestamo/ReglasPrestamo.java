package com.prestalab.prestamo;

import java.time.Duration;
import java.util.EnumSet;
import java.util.Set;

/** Reglas de negocio de los préstamos. */
public final class ReglasPrestamo {

    /** Equipos por solicitud. */
    public static final int MAX_EQUIPOS = 5;
    /** Préstamos abiertos (sin terminar) que puede tener un solicitante. */
    public static final int MAX_ACTIVOS = 3;
    /** Lo más lejos que puede estar la fecha de devolución. */
    public static final Duration PLAZO_MAXIMO = Duration.ofDays(14);
    /** La devolución debe ser al menos este tiempo después de pedir. */
    public static final Duration ANTICIPACION_MINIMA = Duration.ofMinutes(30);

    /** Estados de un préstamo que aún no termina. */
    public static final Set<EstadoPrestamo> ABIERTOS = EnumSet.of(
            EstadoPrestamo.SOLICITADO, EstadoPrestamo.APROBADO,
            EstadoPrestamo.ENTREGADO, EstadoPrestamo.VENCIDO);

    private ReglasPrestamo() {
    }
}
