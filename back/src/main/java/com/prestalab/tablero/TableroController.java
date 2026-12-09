package com.prestalab.tablero;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.prestalab.seguridad.UsuarioActual;

@RestController
@RequestMapping("/api/tablero")
public class TableroController {

    private final TableroService service;

    public TableroController(TableroService service) {
        this.service = service;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ENCARGADO', 'SUPERADMIN')")
    public TableroResponse resumen(@AuthenticationPrincipal Jwt jwt) {
        return service.resumen(UsuarioActual.id(jwt), UsuarioActual.rol(jwt));
    }
}
