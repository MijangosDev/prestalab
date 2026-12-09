package com.prestalab.prestamo;

import java.time.Clock;
import java.time.Instant;
import java.util.EnumSet;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Tarea periódica:
 * <ul>
 * <li>Préstamos ENTREGADOS cuya fecha límite pasó → VENCIDO.</li>
 * <li>Solicitudes que nunca se entregaron y ya pasó su fecha límite → CANCELADO.</li>
 * </ul>
 */
@Component
public class RevisionVencidos {

    static final String NOTA_EXPIRADO = "Cancelado automáticamente: pasó la fecha de devolución sin entregarse";

    private static final Logger log = LoggerFactory.getLogger(RevisionVencidos.class);

    private final PrestamoRepository prestamos;
    private final Clock reloj;

    public RevisionVencidos(PrestamoRepository prestamos, Clock reloj) {
        this.prestamos = prestamos;
        this.reloj = reloj;
    }

    @Scheduled(fixedDelayString = "${app.prestamos.revision-ms}", initialDelay = 60_000)
    @Transactional
    public Resultado revisar() {
        Instant ahora = reloj.instant();

        var vencidos = prestamos.findByEstadoInAndFechaDevolucionLimiteBefore(
                EnumSet.of(EstadoPrestamo.ENTREGADO), ahora);
        vencidos.forEach(p -> p.setEstado(EstadoPrestamo.VENCIDO));

        var expirados = prestamos.findByEstadoInAndFechaDevolucionLimiteBefore(
                EnumSet.of(EstadoPrestamo.SOLICITADO, EstadoPrestamo.APROBADO), ahora);
        expirados.forEach(p -> {
            p.setEstado(EstadoPrestamo.CANCELADO);
            p.setObservaciones(NOTA_EXPIRADO);
        });

        if (!vencidos.isEmpty() || !expirados.isEmpty()) {
            log.info("Revisión de préstamos: {} vencidos, {} cancelados por expirar",
                    vencidos.size(), expirados.size());
        }
        return new Resultado(vencidos.size(), expirados.size());
    }

    public record Resultado(int vencidos, int cancelados) {
    }
}
