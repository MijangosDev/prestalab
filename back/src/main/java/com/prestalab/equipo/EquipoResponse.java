package com.prestalab.equipo;

import com.prestalab.comun.Referencia;

/**
 * @param fotoVersion null si no tiene foto; si tiene, se usa en la URL
 *                    /api/equipos/{id}/foto?v={fotoVersion} para que el navegador
 *                    no muestre una foto vieja guardada en caché.
 */
public record EquipoResponse(
        Long id,
        String numeroInventario,
        String nombre,
        String descripcion,
        EstadoEquipo estado,
        Referencia categoria,
        Referencia laboratorio,
        String fotoVersion) {

    public static EquipoResponse de(Equipo e) {
        return new EquipoResponse(e.getId(), e.getNumeroInventario(), e.getNombre(), e.getDescripcion(),
                e.getEstado(),
                new Referencia(e.getCategoria().getId(), e.getCategoria().getNombre()),
                new Referencia(e.getLaboratorio().getId(), e.getLaboratorio().getNombre()),
                versionFoto(e.getFoto()));
    }

    /** Primeros 8 caracteres del nombre del archivo (cambia cada vez que se sube una foto). */
    public static String versionFoto(String foto) {
        return foto == null ? null : foto.substring(0, Math.min(8, foto.length()));
    }
}
