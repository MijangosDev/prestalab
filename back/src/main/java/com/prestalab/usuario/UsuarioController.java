package com.prestalab.usuario;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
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

/** Administración de usuarios: solo SUPERADMIN. */
@RestController
@RequestMapping("/api/usuarios")
@PreAuthorize("hasRole('SUPERADMIN')")
public class UsuarioController {

    private final UsuarioService service;

    public UsuarioController(UsuarioService service) {
        this.service = service;
    }

    @GetMapping
    public List<UsuarioDetalle> buscar(
            @RequestParam(required = false) Rol rol,
            @RequestParam(required = false) Boolean activo,
            @RequestParam(required = false) String texto) {
        return service.buscar(rol, activo, texto);
    }

    @GetMapping("/{id}")
    public UsuarioDetalle obtener(@PathVariable Long id) {
        return service.obtener(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UsuarioDetalle crear(@Valid @RequestBody UsuarioCrearRequest datos) {
        return service.crear(datos);
    }

    @PutMapping("/{id}")
    public UsuarioDetalle actualizar(@PathVariable Long id, @Valid @RequestBody UsuarioActualizarRequest datos,
            @AuthenticationPrincipal Jwt jwt) {
        return service.actualizar(id, datos, UsuarioActual.id(jwt));
    }

    /** Restablece la contraseña de un usuario. */
    @PutMapping("/{id}/password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void cambiarPassword(@PathVariable Long id, @Valid @RequestBody PasswordRequest datos) {
        service.cambiarPassword(id, datos);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        service.eliminar(id, UsuarioActual.id(jwt));
    }
}
