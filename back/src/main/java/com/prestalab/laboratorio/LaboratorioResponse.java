package com.prestalab.laboratorio;

import java.util.Comparator;
import java.util.List;

import com.prestalab.usuario.Usuario;

public record LaboratorioResponse(
        Long id,
        String nombre,
        String edificio,
        String ubicacion,
        boolean activo,
        List<Encargado> encargados) {

    public record Encargado(Long id, String nombre, String correo) {
    }

    public static LaboratorioResponse de(Laboratorio l) {
        List<Encargado> encargados = l.getEncargados().stream()
                .sorted(Comparator.comparing(Usuario::getNombre))
                .map(u -> new Encargado(u.getId(), u.getNombre(), u.getCorreo()))
                .toList();
        return new LaboratorioResponse(l.getId(), l.getNombre(), l.getEdificio(), l.getUbicacion(),
                l.isActivo(), encargados);
    }
}
