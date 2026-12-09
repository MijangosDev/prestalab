package com.prestalab.auth;

import java.time.Instant;

import com.prestalab.usuario.UsuarioResumen;

/** Lo que recibe el front al iniciar sesión. */
public record SesionRespuesta(String token, Instant expira, UsuarioResumen usuario) {
}
