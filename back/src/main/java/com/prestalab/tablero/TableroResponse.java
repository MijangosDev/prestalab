package com.prestalab.tablero;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import com.prestalab.equipo.EstadoEquipo;
import com.prestalab.prestamo.EstadoPrestamo;

/**
 * Indicadores del tablero.
 *
 * @param prestamos  cantidad de préstamos por estado (todos los estados, con 0 si no hay)
 * @param equipos    cantidad de equipos por estado
 * @param porVencer  préstamos entregados que deben devolverse en las próximas 24 horas
 */
public record TableroResponse(
        Map<EstadoPrestamo, Long> prestamos,
        Map<EstadoEquipo, Long> equipos,
        long sancionesVigentes,
        List<EquipoPedido> masPedidos,
        List<PorVencer> porVencer) {

    public record EquipoPedido(Long id, String nombre, String numeroInventario, long veces) {
    }

    public record PorVencer(Long prestamoId, String solicitante, String laboratorio, Instant fechaDevolucionLimite) {
    }
}
