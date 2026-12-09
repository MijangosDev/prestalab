package com.prestalab.auth;

import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.emptyString;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.jayway.jsonpath.JsonPath;
import com.prestalab.seguridad.ConfigSeguridadPrueba;
import com.prestalab.usuario.Rol;
import com.prestalab.usuario.Usuario;
import com.prestalab.usuario.UsuarioRepository;

@WebMvcTest(controllers = {AuthController.class, RutaSoloAdminPrueba.class})
@Import({ConfigSeguridadPrueba.class, AuthService.class, LimiteIntentosLogin.class})
@ActiveProfiles("test")
class AuthControllerTest {

    private static final String PASSWORD = "Secreta123";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private LimiteIntentosLogin limiteIntentos;

    @MockitoBean
    private UsuarioRepository usuarios;

    private Usuario admin;
    private Usuario alumno;

    @BeforeEach
    void preparar() {
        limiteIntentos.limpiar();
        admin = usuario(1L, "admin@prestalab.mx", Rol.SUPERADMIN, true);
        alumno = usuario(2L, "alumno@prestalab.mx", Rol.SOLICITANTE, true);
        given(usuarios.findByCorreoIgnoreCase(anyString())).willReturn(Optional.empty());
        given(usuarios.findByCorreoIgnoreCase("admin@prestalab.mx")).willReturn(Optional.of(admin));
        given(usuarios.findByCorreoIgnoreCase("alumno@prestalab.mx")).willReturn(Optional.of(alumno));
        given(usuarios.findById(1L)).willReturn(Optional.of(admin));
        given(usuarios.findById(2L)).willReturn(Optional.of(alumno));
    }

    @Test
    void loginCorrectoDevuelveTokenYUsuarioSinPassword() throws Exception {
        mvc.perform(login("admin@prestalab.mx", PASSWORD))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").value(not(emptyString())))
                .andExpect(jsonPath("$.expira").exists())
                .andExpect(jsonPath("$.usuario.rol").value("SUPERADMIN"))
                .andExpect(jsonPath("$.usuario.password").doesNotExist());
    }

    @Test
    void passwordIncorrectaYCorreoInexistenteDanElMismoMensaje() throws Exception {
        mvc.perform(login("admin@prestalab.mx", "otra-cosa"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.mensaje").value(AuthService.CREDENCIALES_INCORRECTAS));
        mvc.perform(login("nadie@prestalab.mx", PASSWORD))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.mensaje").value(AuthService.CREDENCIALES_INCORRECTAS));
    }

    @Test
    void cuentaDesactivadaNoPuedeEntrar() throws Exception {
        alumno.setActivo(false);
        mvc.perform(login("alumno@prestalab.mx", PASSWORD))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.mensaje").value(AuthService.CUENTA_DESACTIVADA));
    }

    @Test
    void datosInvalidosRespondenErroresPorCampo() throws Exception {
        mvc.perform(login("no-es-correo", ""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.correo").value("El correo no es válido"))
                .andExpect(jsonPath("$.campos.password").value("Escribe tu contraseña"));
    }

    @Test
    void cincoFallosBloqueanElCorreo() throws Exception {
        for (int i = 0; i < LimiteIntentosLogin.MAX_INTENTOS; i++) {
            mvc.perform(login("alumno@prestalab.mx", "mala")).andExpect(status().isUnauthorized());
        }
        // Bloqueado aunque ahora la contraseña sea correcta
        mvc.perform(login("alumno@prestalab.mx", PASSWORD))
                .andExpect(status().isTooManyRequests());
    }

    @Test
    void yoDevuelveElUsuarioDelToken() throws Exception {
        mvc.perform(get("/api/auth/yo").header("Authorization", "Bearer " + token("alumno@prestalab.mx")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.correo").value("alumno@prestalab.mx"))
                .andExpect(jsonPath("$.rol").value("SOLICITANTE"));
    }

    @Test
    void rutaDeAdminRechazaAOtrosRoles() throws Exception {
        mvc.perform(get("/api/prueba/solo-admin")
                        .header("Authorization", "Bearer " + token("alumno@prestalab.mx")))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.mensaje").value("No tienes permiso para realizar esta acción"));
    }

    @Test
    void rutaDeAdminPermiteAlSuperAdmin() throws Exception {
        mvc.perform(get("/api/prueba/solo-admin")
                        .header("Authorization", "Bearer " + token("admin@prestalab.mx")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.acceso").value("ok"));
    }

    private String token(String correo) throws Exception {
        String cuerpo = mvc.perform(login(correo, PASSWORD))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(cuerpo, "$.token");
    }

    private static org.springframework.test.web.servlet.RequestBuilder login(String correo, String password) {
        return post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"correo\":\"%s\",\"password\":\"%s\"}".formatted(correo, password));
    }

    private Usuario usuario(Long id, String correo, Rol rol, boolean activo) {
        Usuario u = new Usuario();
        u.setId(id);
        u.setNombre("Usuario " + id);
        u.setCorreo(correo);
        u.setPassword(passwordEncoder.encode(PASSWORD));
        u.setRol(rol);
        u.setActivo(activo);
        return u;
    }
}
