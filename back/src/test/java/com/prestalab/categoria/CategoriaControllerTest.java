package com.prestalab.categoria;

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

import com.prestalab.PruebaIntegracion;

class CategoriaControllerTest extends PruebaIntegracion {

    @Autowired
    private CategoriaRepository categorias;

    @Test
    void elSuperAdminCreaEditaYEliminaUnaCategoria() throws Exception {
        String json = mvc.perform(post("/api/categorias").header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"  Laptops   gamer \",\"descripcion\":\"Equipos portátiles\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.nombre").value("Laptops gamer"))
                .andExpect(jsonPath("$.activo").value(true))
                .andReturn().getResponse().getContentAsString();
        Integer id = com.jayway.jsonpath.JsonPath.read(json, "$.id");

        mvc.perform(put("/api/categorias/" + id).header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Laptops\",\"activo\":false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombre").value("Laptops"))
                .andExpect(jsonPath("$.activo").value(false));

        mvc.perform(delete("/api/categorias/" + id).header("Authorization", bearer(admin)))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/categorias/" + id).header("Authorization", bearer(admin)))
                .andExpect(status().isNotFound());
    }

    @Test
    void noPermiteNombresDuplicados() throws Exception {
        crear("Proyectores", true);
        mvc.perform(post("/api/categorias").header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"proyectores\"}"))
                .andExpect(status().isConflict());
    }

    @Test
    void validaLosDatos() throws Exception {
        mvc.perform(post("/api/categorias").header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.nombre").value("Escribe el nombre"));
    }

    @Test
    void otrosRolesNoPuedenModificar() throws Exception {
        mvc.perform(post("/api/categorias").header("Authorization", bearer(alumno))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Cables\"}"))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/categorias").header("Authorization", bearer(encargado))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Cables\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void elSolicitanteSoloVeLasActivas() throws Exception {
        crear("Cables", true);
        crear("Obsoletos", false);
        mvc.perform(get("/api/categorias").header("Authorization", bearer(alumno)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].nombre").value("Cables"));
        mvc.perform(get("/api/categorias").header("Authorization", bearer(admin)))
                .andExpect(jsonPath("$", hasSize(2)));
    }

    private Categoria crear(String nombre, boolean activo) {
        Categoria c = new Categoria();
        c.setNombre(nombre);
        c.setActivo(activo);
        return categorias.save(c);
    }
}
