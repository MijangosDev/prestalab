package com.prestalab.usuario;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Al arrancar, si no existe ningún SUPERADMIN, lo crea con los datos de las
 * variables de entorno. Así cada ambiente (local, test, prod) tiene su propio
 * administrador sin escribir contraseñas en el código.
 */
@Component
public class SuperAdminInicial implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(SuperAdminInicial.class);
    private static final int LONGITUD_MINIMA = 8;

    private final UsuarioRepository usuarios;
    private final PasswordEncoder passwordEncoder;
    private final SuperAdminProperties propiedades;

    public SuperAdminInicial(UsuarioRepository usuarios, PasswordEncoder passwordEncoder,
            SuperAdminProperties propiedades) {
        this.usuarios = usuarios;
        this.passwordEncoder = passwordEncoder;
        this.propiedades = propiedades;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (usuarios.existsByRol(Rol.SUPERADMIN)) {
            return;
        }
        String correo = vacioANull(propiedades.correo());
        String password = propiedades.password() == null || propiedades.password().isBlank()
                ? null : propiedades.password();
        if (correo == null || password == null) {
            log.warn("No hay SuperAdmin y faltan SUPERADMIN_CORREO / SUPERADMIN_PASSWORD: no se creó ninguno");
            return;
        }
        if (password.length() < LONGITUD_MINIMA) {
            throw new IllegalStateException(
                    "SUPERADMIN_PASSWORD debe tener al menos " + LONGITUD_MINIMA + " caracteres");
        }
        if (usuarios.existsByCorreoIgnoreCase(correo)) {
            throw new IllegalStateException(
                    "El correo de SUPERADMIN_CORREO ya pertenece a otro usuario");
        }
        Usuario admin = new Usuario();
        admin.setNombre(propiedades.nombre() == null || propiedades.nombre().isBlank()
                ? "Administrador" : propiedades.nombre().trim());
        admin.setCorreo(correo.toLowerCase());
        admin.setPassword(passwordEncoder.encode(password));
        admin.setRol(Rol.SUPERADMIN);
        usuarios.save(admin);
        log.info("SuperAdmin inicial creado: {}", admin.getCorreo());
    }

    private static String vacioANull(String valor) {
        return valor == null || valor.isBlank() ? null : valor.trim();
    }
}
