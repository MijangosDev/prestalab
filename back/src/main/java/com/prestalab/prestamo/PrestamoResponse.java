package com.prestalab.prestamo;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;

import com.prestalab.comun.Referencia;
import com.prestalab.equipo.Equipo;
import com.prestalab.equipo.EquipoResponse;
import com.prestalab.usuario.Usuario;

/**
 * @param atrasado true si se pasó (o se está pasando) de la fecha límite de devolución
 */
public record PrestamoResponse(
        Long id,
        EstadoPrestamo estado,
        Solicitante solicitante,
        Referencia laboratorio,
        Instant fechaSolicitud,
        Instant fechaDevolucionLimite,
        Instant fechaEntrega,
        Instant fechaDevolucion,
        Referencia atendidoPor,
        String motivo,
        String observaciones,
        boolean atrasado,
        List<EquipoPrestado> equipos) {

    public record Solicitante(Long id, String nombre, String correo, String matricula) {
    }

    public record EquipoPrestado(Long id, String numeroInventario, String nombre, String fotoVersion,
            EstadoDevolucion estadoDevolucion) {
    }

    public static PrestamoResponse de(Prestamo p, Instant ahora) {
        Usuario s = p.getSolicitante();
        Usuario atendio = p.getAtendidoPor();
        List<EquipoPrestado> equipos = p.getEquipos().stream()
                .map(pe -> {
                    Equipo e = pe.getEquipo();
                    return new EquipoPrestado(e.getId(), e.getNumeroInventario(), e.getNombre(),
                            EquipoResponse.versionFoto(e.getFoto()), pe.getEstadoDevolucion());
                })
                .sorted(Comparator.comparing(EquipoPrestado::nombre))
                .toList();
        return new PrestamoResponse(
                p.getId(),
                p.getEstado(),
                new Solicitante(s.getId(), s.getNombre(), s.getCorreo(), s.getMatricula()),
                new Referencia(p.getLaboratorio().getId(), p.getLaboratorio().getNombre()),
                p.getFechaSolicitud(),
                p.getFechaDevolucionLimite(),
                p.getFechaEntrega(),
                p.getFechaDevolucion(),
                atendio == null ? null : new Referencia(atendio.getId(), atendio.getNombre()),
                p.getMotivo(),
                p.getObservaciones(),
                atrasado(p, ahora),
                equipos);
    }

    private static boolean atrasado(Prestamo p, Instant ahora) {
        return switch (p.getEstado()) {
            case ENTREGADO, VENCIDO -> ahora.isAfter(p.getFechaDevolucionLimite());
            case DEVUELTO -> p.getFechaDevolucion() != null
                    && p.getFechaDevolucion().isAfter(p.getFechaDevolucionLimite());
            default -> false;
        };
    }
}
