package com.prestalab.sancion;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.prestalab.seguridad.UsuarioActual;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/sanciones")
public class SancionController {

    private final SancionService service;

    public SancionController(SancionService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ENCARGADO', 'SUPERADMIN')")
    public SancionResponse registrar(@Valid @RequestBody SancionRequest datos, @AuthenticationPrincipal Jwt jwt) {
        return service.registrar(datos, UsuarioActual.id(jwt), UsuarioActual.rol(jwt));
    }

    @PutMapping("/{id}/levantar")
    @PreAuthorize("hasAnyRole('ENCARGADO', 'SUPERADMIN')")
    public SancionResponse levantar(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        return service.levantar(id, UsuarioActual.id(jwt), UsuarioActual.rol(jwt));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ENCARGADO', 'SUPERADMIN')")
    public List<SancionResponse> listar(@RequestParam(defaultValue = "false") boolean vigentes,
            @AuthenticationPrincipal Jwt jwt) {
        return service.listar(UsuarioActual.id(jwt), UsuarioActual.rol(jwt), vigentes);
    }

    @GetMapping("/mias")
    @PreAuthorize("hasRole('SOLICITANTE')")
    public List<SancionResponse> mias(@AuthenticationPrincipal Jwt jwt) {
        return service.mias(UsuarioActual.id(jwt));
    }
}
