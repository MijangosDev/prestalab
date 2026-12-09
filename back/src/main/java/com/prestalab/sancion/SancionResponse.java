package com.prestalab.sancion;

import java.time.Instant;

import com.prestalab.comun.Referencia;
import com.prestalab.prestamo.Prestamo;
import com.prestalab.usuario.Usuario;

/** @param vigente activa y todavía no termina: impide pedir préstamos */
public record SancionResponse(
        Long id,
        Referencia usuario,
        Long prestamoId,
        Referencia laboratorio,
        TipoSancion tipo,
        String motivo,
        Instant fechaInicio,
        Instant fechaFin,
        boolean activa,
        boolean vigente,
        Referencia registradaPor) {

    public static SancionResponse de(Sancion s, Instant ahora) {
        Usuario u = s.getUsuario();
        Prestamo p = s.getPrestamo();
        Usuario r = s.getRegistradaPor();
        return new SancionResponse(
                s.getId(),
                new Referencia(u.getId(), u.getNombre()),
                p == null ? null : p.getId(),
                p == null ? null : new Referencia(p.getLaboratorio().getId(), p.getLaboratorio().getNombre()),
                s.getTipo(),
                s.getMotivo(),
                s.getFechaInicio(),
                s.getFechaFin(),
                s.isActiva(),
                s.isActiva() && s.getFechaFin().isAfter(ahora),
                r == null ? null : new Referencia(r.getId(), r.getNombre()));
    }
}
