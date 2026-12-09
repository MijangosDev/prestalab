package com.prestalab.usuario;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.prestalab.PruebaIntegracion;
import com.prestalab.laboratorio.Laboratorio;
import com.prestalab.laboratorio.LaboratorioRepository;

class UsuarioControllerTest extends PruebaIntegracion {

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private LaboratorioRepository laboratorios;

    @Test
    void creaUnUsuarioConPasswordCifradaYSinDevolverla() throws Exception {
        mvc.perform(post("/api/usuarios").header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nombre":"Bety Docente","correo":"Bety@Prueba.MX","matricula":"D-1020",
                                 "rol":"SOLICITANTE","password":"Clave2026"}"""))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.correo").value("bety@prueba.mx"))
                .andExpect(jsonPath("$.password").doesNotExist());
        Usuario creado = usuarioRepository.findByCorreoIgnoreCase("bety@prueba.mx").orElseThrow();
        assertThat(creado.getPassword()).startsWith("$2");
        assertThat(passwordEncoder.matches("Clave2026", creado.getPassword())).isTrue();
    }

    @Test
    void rechazaCorreoDuplicadoYPasswordDebil() throws Exception {
        mvc.perform(post("/api/usuarios").header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nombre":"Otro","correo":"alumno@prueba.mx","rol":"SOLICITANTE","password":"Clave2026"}"""))
                .andExpect(status().isConflict());
        mvc.perform(post("/api/usuarios").header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nombre":"Otro","correo":"otro@prueba.mx","rol":"SOLICITANTE","password":"solotexto"}"""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.password").value("Debe incluir letras y números"));
    }

    @Test
    void buscaPorRolYTexto() throws Exception {
        mvc.perform(get("/api/usuarios").param("rol", "ENCARGADO").header("Authorization", bearer(admin)))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].nombre").value("Eva Encargada"));
        mvc.perform(get("/api/usuarios").param("texto", "ALAN").header("Authorization", bearer(admin)))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].correo").value("alumno@prueba.mx"));
    }

    @Test
    void elSuperAdminNoPuedeQuitarseElRolNiEliminarse() throws Exception {
        mvc.perform(put("/api/usuarios/" + admin.getId()).header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nombre":"Ana Admin","correo":"admin@prueba.mx","rol":"SOLICITANTE","activo":true}"""))
                .andExpect(status().isConflict());
        mvc.perform(delete("/api/usuarios/" + admin.getId()).header("Authorization", bearer(admin)))
                .andExpect(status().isConflict());
    }

    @Test
    void alDejarDeSerEncargadoSaleDeSusLaboratorios() throws Exception {
        Laboratorio lab = new Laboratorio();
        lab.setNombre("Lab Robótica");
        lab.setEdificio("D4");
        lab.getEncargados().add(encargado);
        laboratorios.save(lab);

        mvc.perform(put("/api/usuarios/" + encargado.getId()).header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nombre":"Eva","correo":"encargado@prueba.mx","rol":"SOLICITANTE","activo":true}"""))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rol").value("SOLICITANTE"));
        assertThat(laboratorios.findByEncargados_IdOrderByNombreAsc(encargado.getId())).isEmpty();
    }

    @Test
    void restableceLaPassword() throws Exception {
        mvc.perform(put("/api/usuarios/" + alumno.getId() + "/password").header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"password\":\"NuevaClave1\"}"))
                .andExpect(status().isNoContent());
        assertThat(passwordEncoder.matches("NuevaClave1",
                usuarioRepository.findById(alumno.getId()).orElseThrow().getPassword())).isTrue();
    }

    @Test
    void eliminaUnUsuarioSinHistorial() throws Exception {
        mvc.perform(delete("/api/usuarios/" + alumno.getId()).header("Authorization", bearer(admin)))
                .andExpect(status().isNoContent());
        assertThat(usuarioRepository.findById(alumno.getId())).isEmpty();
    }

    @Test
    void soloElSuperAdminAdministraUsuarios() throws Exception {
        mvc.perform(get("/api/usuarios").header("Authorization", bearer(encargado)))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/usuarios").header("Authorization", bearer(alumno)))
                .andExpect(status().isForbidden());
    }
}
