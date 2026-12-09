package com.prestalab.salud;

import java.time.Instant;
import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Ruta pública para comprobar que el back está arriba (pruebas de humo y monitoreo).
 */
@RestController
@RequestMapping("/api/salud")
public class SaludController {

    @GetMapping
    public Map<String, Object> salud() {
        return Map.of(
                "estado", "ok",
                "servicio", "prestalab",
                "hora", Instant.now().toString());
    }
}
