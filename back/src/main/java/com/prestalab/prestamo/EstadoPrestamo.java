package com.prestalab.prestamo;

/**
 * Estados del préstamo.
 *
 * <pre>
 * SOLICITADO -> APROBADO -> ENTREGADO -> DEVUELTO
 * SOLICITADO -> RECHAZADO | CANCELADO
 * APROBADO   -> CANCELADO
 * ENTREGADO  -> VENCIDO (pasó la fecha límite) -> DEVUELTO
 * </pre>
 */
public enum EstadoPrestamo {
    SOLICITADO,
    APROBADO,
    RECHAZADO,
    CANCELADO,
    ENTREGADO,
    VENCIDO,
    DEVUELTO
}
