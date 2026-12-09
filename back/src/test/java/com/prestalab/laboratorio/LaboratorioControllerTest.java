package com.prestalab.laboratorio;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import com.jayway.jsonpath.JsonPath;
import com.prestalab.PruebaIntegracion;

class LaboratorioControllerTest extends PruebaIntegracion {

    @Test
    void elSuperAdminCreaUnLaboratorioConEncargado() throws Exception {
        mvc.perform(post("/api/laboratorios").header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nombre":"Lab de Redes","edificio":"Docencia 3","ubicacion":"Planta alta",
                                 "encargadoIds":[%d]}""".formatted(encargado.getId())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.nombre").value("Lab de Redes"))
                .andExpect(jsonPath("$.encargados", hasSize(1)))
                .andExpect(jsonPath("$.encargados[0].nombre").value("Eva Encargada"));
    }

    @Test
    void soloAceptaEncargadosComoResponsables() throws Exception {
        mvc.perform(post("/api/laboratorios").header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nombre":"Lab A","edificio":"D1","encargadoIds":[%d]}""".formatted(alumno.getId())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("Alan Alumno no es un encargado activo"));
        mvc.perform(post("/api/laboratorios").header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Lab A\",\"edificio\":\"D1\",\"encargadoIds\":[9999]}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void elEncargadoVeSusLaboratorios() throws Exception {
        crear("Lab Electrónica", encargado.getId());
        crear("Lab Química", null);
        mvc.perform(get("/api/laboratorios/mios").header("Authorization", bearer(encargado)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].nombre").value("Lab Electrónica"));
        mvc.perform(get("/api/laboratorios/mios").header("Authorization", bearer(alumno)))
                .andExpect(status().isForbidden());
    }

    @Test
    void editarCambiaEncargadosYDesactivarLoOcultaAlSolicitante() throws Exception {
        Integer id = crear("Lab Física", encargado.getId());
        mvc.perform(put("/api/laboratorios/" + id).header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Lab Física\",\"edificio\":\"D2\",\"activo\":false,\"encargadoIds\":[]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.encargados", hasSize(0)))
                .andExpect(jsonPath("$.activo").value(false));
        mvc.perform(get("/api/laboratorios").header("Authorization", bearer(alumno)))
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void eliminarYPermisos() throws Exception {
        Integer id = crear("Lab Temporal", null);
        mvc.perform(delete("/api/laboratorios/" + id).header("Authorization", bearer(encargado)))
                .andExpect(status().isForbidden());
        mvc.perform(delete("/api/laboratorios/" + id).header("Authorization", bearer(admin)))
                .andExpect(status().isNoContent());
    }

    private Integer crear(String nombre, Long encargadoId) throws Exception {
        String ids = encargadoId == null ? "[]" : "[" + encargadoId + "]";
        String json = mvc.perform(post("/api/laboratorios").header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"%s\",\"edificio\":\"D1\",\"encargadoIds\":%s}".formatted(nombre, ids)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(json, "$.id");
    }
}
