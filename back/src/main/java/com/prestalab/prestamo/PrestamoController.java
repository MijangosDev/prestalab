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
import org.springframework.web.bind.annotation.RequestParam;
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

    // ---------------------------------------------------------------- Encargado

    /** Préstamos por atender; ?estado=SOLICITADO&estado=APROBADO... (sin estado: los abiertos). */
    @GetMapping("/bandeja")
    @PreAuthorize("hasAnyRole('ENCARGADO', 'SUPERADMIN')")
    public List<PrestamoResponse> bandeja(@RequestParam(required = false) List<EstadoPrestamo> estado,
            @AuthenticationPrincipal Jwt jwt) {
        return service.bandeja(UsuarioActual.id(jwt), UsuarioActual.rol(jwt), estado);
    }

    @PutMapping("/{id}/aprobar")
    @PreAuthorize("hasAnyRole('ENCARGADO', 'SUPERADMIN')")
    public PrestamoResponse aprobar(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        return service.aprobar(id, UsuarioActual.id(jwt), UsuarioActual.rol(jwt));
    }

    @PutMapping("/{id}/rechazar")
    @PreAuthorize("hasAnyRole('ENCARGADO', 'SUPERADMIN')")
    public PrestamoResponse rechazar(@PathVariable Long id, @Valid @RequestBody RechazoRequest datos,
            @AuthenticationPrincipal Jwt jwt) {
        return service.rechazar(id, datos, UsuarioActual.id(jwt), UsuarioActual.rol(jwt));
    }

    @PutMapping("/{id}/entregar")
    @PreAuthorize("hasAnyRole('ENCARGADO', 'SUPERADMIN')")
    public PrestamoResponse entregar(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        return service.entregar(id, UsuarioActual.id(jwt), UsuarioActual.rol(jwt));
    }

    @PutMapping("/{id}/devolver")
    @PreAuthorize("hasAnyRole('ENCARGADO', 'SUPERADMIN')")
    public PrestamoResponse devolver(@PathVariable Long id, @Valid @RequestBody DevolucionRequest datos,
            @AuthenticationPrincipal Jwt jwt) {
        return service.devolver(id, datos, UsuarioActual.id(jwt), UsuarioActual.rol(jwt));
    }

    // ---------------------------------------------------------------- Consulta

    /** Historial de todos los préstamos: ?estado=...&laboratorioId=... */
    @GetMapping
    @PreAuthorize("hasRole('SUPERADMIN')")
    public List<PrestamoResponse> historial(@RequestParam(required = false) EstadoPrestamo estado,
            @RequestParam(required = false) Long laboratorioId) {
        return service.historial(estado, laboratorioId);
    }

    @GetMapping("/{id}")
    public PrestamoResponse obtener(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        return service.obtener(id, UsuarioActual.id(jwt), UsuarioActual.rol(jwt));
    }
}
