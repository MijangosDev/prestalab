package com.prestalab.auth;

import java.util.Map;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Controlador solo de pruebas para comprobar los permisos por rol. */
@RestController
class RutaSoloAdminPrueba {

    @GetMapping("/api/prueba/solo-admin")
    @PreAuthorize("hasRole('SUPERADMIN')")
    Map<String, String> soloAdmin() {
        return Map.of("acceso", "ok");
    }
}
