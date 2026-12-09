package com.prestalab.equipo;

import java.time.Duration;
import java.util.List;

import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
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
import org.springframework.web.multipart.MultipartFile;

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

    /** Disponible ↔ mantenimiento (encargado de su laboratorio); baja solo el SuperAdmin. */
    @PutMapping("/{id}/estado")
    @PreAuthorize("hasAnyRole('ENCARGADO', 'SUPERADMIN')")
    public EquipoResponse cambiarEstado(@PathVariable Long id, @Valid @RequestBody EstadoEquipoRequest datos,
            @AuthenticationPrincipal Jwt jwt) {
        return service.cambiarEstado(id, datos.estado(), UsuarioActual.id(jwt), UsuarioActual.rol(jwt));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('SUPERADMIN')")
    public void eliminar(@PathVariable Long id) {
        service.eliminar(id);
    }

    /** Sube o reemplaza la foto (campo "archivo": JPG, PNG o WEBP de hasta 5 MB). */
    @PutMapping(path = "/{id}/foto", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasRole('SUPERADMIN')")
    public EquipoResponse ponerFoto(@PathVariable Long id, @RequestParam("archivo") MultipartFile archivo) {
        return service.ponerFoto(id, archivo);
    }

    @DeleteMapping("/{id}/foto")
    @PreAuthorize("hasRole('SUPERADMIN')")
    public EquipoResponse quitarFoto(@PathVariable Long id) {
        return service.quitarFoto(id);
    }

    /**
     * Pública para que funcione en etiquetas img (que no envían el token).
     * La URL lleva ?v=fotoVersion, así que se puede guardar en caché mucho tiempo.
     */
    @GetMapping("/{id}/foto")
    public ResponseEntity<Resource> foto(@PathVariable Long id) {
        EquipoService.FotoArchivo foto = service.foto(id);
        return ResponseEntity.ok()
                .contentType(foto.tipo())
                .cacheControl(CacheControl.maxAge(Duration.ofDays(7)).cachePublic())
                .body(new FileSystemResource(foto.ruta()));
    }
}
