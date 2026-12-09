package com.prestalab.laboratorio;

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
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.prestalab.seguridad.UsuarioActual;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/laboratorios")
public class LaboratorioController {

    private final LaboratorioService service;

    public LaboratorioController(LaboratorioService service) {
        this.service = service;
    }

    /** Cualquier usuario: los activos. El SuperAdmin ve también los inactivos. */
    @GetMapping
    public List<LaboratorioResponse> listar(@AuthenticationPrincipal Jwt jwt) {
        return service.listar(UsuarioActual.esSuperAdmin(jwt));
    }

    /** Laboratorios que atiende el encargado que hace la petición. */
    @GetMapping("/mios")
    @PreAuthorize("hasRole('ENCARGADO')")
    public List<LaboratorioResponse> mios(@AuthenticationPrincipal Jwt jwt) {
        return service.deEncargado(UsuarioActual.id(jwt));
    }

    @GetMapping("/{id}")
    public LaboratorioResponse obtener(@PathVariable Long id) {
        return service.obtener(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('SUPERADMIN')")
    public LaboratorioResponse crear(@Valid @RequestBody LaboratorioRequest datos) {
        return service.crear(datos);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('SUPERADMIN')")
    public LaboratorioResponse actualizar(@PathVariable Long id, @Valid @RequestBody LaboratorioRequest datos) {
        return service.actualizar(id, datos);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('SUPERADMIN')")
    public void eliminar(@PathVariable Long id) {
        service.eliminar(id);
    }
}
