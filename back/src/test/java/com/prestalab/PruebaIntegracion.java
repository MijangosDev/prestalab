package com.prestalab;

import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.prestalab.seguridad.TokenService;
import com.prestalab.usuario.Rol;
import com.prestalab.usuario.Usuario;
import com.prestalab.usuario.UsuarioRepository;

/**
 * Base de las pruebas de integración: levanta la app completa con H2 en memoria,
 * crea un usuario de cada rol y deshace los cambios al terminar cada prueba.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
public abstract class PruebaIntegracion {

    protected static final String PASSWORD = "Secreta123";

    @Autowired
    protected MockMvc mvc;

    @Autowired
    protected UsuarioRepository usuarioRepository;

    @Autowired
    private TokenService tokenService;

    @Autowired
    private PasswordEncoder passwordEncoder;

    protected Usuario admin;
    protected Usuario encargado;
    protected Usuario alumno;

    @BeforeEach
    void crearUsuariosBase() {
        admin = crearUsuario("Ana Admin", "admin@prueba.mx", Rol.SUPERADMIN);
        encargado = crearUsuario("Eva Encargada", "encargado@prueba.mx", Rol.ENCARGADO);
        alumno = crearUsuario("Alan Alumno", "alumno@prueba.mx", Rol.SOLICITANTE);
    }

    protected Usuario crearUsuario(String nombre, String correo, Rol rol) {
        Usuario u = new Usuario();
        u.setNombre(nombre);
        u.setCorreo(correo);
        u.setPassword(passwordEncoder.encode(PASSWORD));
        u.setRol(rol);
        return usuarioRepository.save(u);
    }

    /** Valor listo para la cabecera Authorization. */
    protected String bearer(Usuario usuario) {
        return "Bearer " + tokenService.emitir(usuario).token();
    }
}
