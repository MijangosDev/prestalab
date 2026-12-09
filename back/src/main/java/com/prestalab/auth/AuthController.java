package com.prestalab.auth;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.prestalab.seguridad.UsuarioActual;
import com.prestalab.usuario.UsuarioResumen;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    /** Pública: correo y contraseña a cambio de un token. */
    @PostMapping("/login")
    public SesionRespuesta login(@Valid @RequestBody LoginRequest solicitud) {
        return authService.login(solicitud);
    }

    /** Datos del usuario dueño del token (el front lo usa al recargar la página). */
    @GetMapping("/yo")
    public UsuarioResumen yo(@AuthenticationPrincipal Jwt jwt) {
        return authService.perfil(UsuarioActual.id(jwt));
    }
}
