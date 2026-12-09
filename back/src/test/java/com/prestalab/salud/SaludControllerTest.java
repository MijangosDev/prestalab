package com.prestalab.salud;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import com.prestalab.seguridad.ConfigSeguridadPrueba;

@WebMvcTest(SaludController.class)
@Import(ConfigSeguridadPrueba.class)
@ActiveProfiles("test")
class SaludControllerTest {

    @Autowired
    private MockMvc mvc;

    @Test
    void saludEsPublicaYRespondeOk() throws Exception {
        mvc.perform(get("/api/salud"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("ok"))
                .andExpect(jsonPath("$.servicio").value("prestalab"));
    }

    @Test
    void rutaProtegidaSinTokenRespondeNoAutorizado() throws Exception {
        mvc.perform(get("/api/equipos"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.mensaje").value("Inicia sesión para continuar"));
    }

    @Test
    void tokenFalsoEsRechazado() throws Exception {
        mvc.perform(get("/api/equipos").header("Authorization", "Bearer token.falso.123"))
                .andExpect(status().isUnauthorized());
    }
}
