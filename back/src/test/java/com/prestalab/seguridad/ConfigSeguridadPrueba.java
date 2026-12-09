package com.prestalab.seguridad;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Import;

import com.prestalab.config.SecurityConfig;

/** Carga la seguridad real (JWT, roles, respuestas 401/403) en las pruebas de controladores. */
@TestConfiguration
@EnableConfigurationProperties(JwtProperties.class)
@Import({SecurityConfig.class, JwtConfig.class, RespuestasSeguridad.class, TokenService.class})
public class ConfigSeguridadPrueba {
}
