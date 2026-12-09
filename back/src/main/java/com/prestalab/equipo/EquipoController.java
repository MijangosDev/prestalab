package com.prestalab.equipo;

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
import com.prestalab.usuario.Rol;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/equipos")
public class EquipoController {

    private final EquipoService service;

    public EquipoController(EquipoService service) {
        this.service = service;
    }

    /**
     * Búsqueda con filtros opcionales. El solicitante solo ve el catálogo:
     * equipos disponibles de laboratorios y categorías activos.
     */
    @GetMapping
    public List<EquipoResponse> buscar(
            @RequestParam(required = false) EstadoEquipo estado,
            @RequestParam(required = false) Long laboratorioId,
            @RequestParam(required = false) Long categoriaId,
            @RequestParam(required = false) String texto,
            @AuthenticationPrincipal Jwt jwt) {
        boolean catalogo = UsuarioActual.rol(jwt) == Rol.SOLICITANTE;
        return service.buscar(estado, laboratorioId, categoriaId, texto, catalogo);
    }

    @GetMapping("/{id}")
    public EquipoResponse obtener(@PathVariable Long id) {
        return service.obtener(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('SUPERADMIN')")
    public EquipoResponse crear(@Valid @RequestBody EquipoRequest datos) {
        return service.crear(datos);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('SUPERADMIN')")
    public EquipoResponse actualizar(@PathVariable Long id, @Valid @RequestBody EquipoRequest datos) {
        return service.actualizar(id, datos);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('SUPERADMIN')")
    public void eliminar(@PathVariable Long id) {
        service.eliminar(id);
    }
}
