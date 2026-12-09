package com.prestalab.comun;

import java.time.Instant;
import java.util.Map;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * Formato único de los errores de la API.
 *
 * @param estado  código HTTP
 * @param mensaje texto para mostrar al usuario
 * @param campos  errores de validación por campo (solo en 400 de validación)
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ErrorRespuesta(int estado, String mensaje, Map<String, String> campos, Instant hora) {

    public static ErrorRespuesta de(int estado, String mensaje) {
        return new ErrorRespuesta(estado, mensaje, null, Instant.now());
    }

    public static ErrorRespuesta conCampos(int estado, String mensaje, Map<String, String> campos) {
        return new ErrorRespuesta(estado, mensaje, campos, Instant.now());
    }
}
