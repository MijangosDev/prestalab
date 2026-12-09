package com.prestalab.prestamo;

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
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.prestalab.seguridad.UsuarioActual;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/prestamos")
public class PrestamoController {

    private final PrestamoService service;

    public PrestamoController(PrestamoService service) {
        this.service = service;
    }

    // ---------------------------------------------------------------- Solicitante

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('SOLICITANTE')")
    public PrestamoResponse solicitar(@Valid @RequestBody PrestamoRequest datos, @AuthenticationPrincipal Jwt jwt) {
        return service.solicitar(UsuarioActual.id(jwt), datos);
    }

    @GetMapping("/mios")
    @PreAuthorize("hasRole('SOLICITANTE')")
    public List<PrestamoResponse> mios(@AuthenticationPrincipal Jwt jwt) {
        return service.mios(UsuarioActual.id(jwt));
    }

    @PutMapping("/{id}/cancelar")
    @PreAuthorize("hasRole('SOLICITANTE')")
    public PrestamoResponse cancelar(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        return service.cancelar(id, UsuarioActual.id(jwt));
    }

    // ---------------------------------------------------------------- Consulta

    @GetMapping("/{id}")
    public PrestamoResponse obtener(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        return service.obtener(id, UsuarioActual.id(jwt), UsuarioActual.rol(jwt));
    }
}
