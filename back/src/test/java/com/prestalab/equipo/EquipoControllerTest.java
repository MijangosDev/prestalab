package com.prestalab.equipo;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;

import com.prestalab.PruebaIntegracion;
import com.prestalab.categoria.Categoria;
import com.prestalab.categoria.CategoriaRepository;
import com.prestalab.laboratorio.Laboratorio;
import com.prestalab.laboratorio.LaboratorioRepository;

class EquipoControllerTest extends PruebaIntegracion {

    @Autowired
    private CategoriaRepository categorias;

    @Autowired
    private LaboratorioRepository laboratorios;

    @Autowired
    private EquipoRepository equipos;

    private Categoria laptops;
    private Laboratorio labRedes;

    @BeforeEach
    void catalogos() {
        laptops = new Categoria();
        laptops.setNombre("Laptops");
        categorias.save(laptops);
        labRedes = new Laboratorio();
        labRedes.setNombre("Lab Redes");
        labRedes.setEdificio("D3");
        laboratorios.save(labRedes);
    }

    @Test
    void elSuperAdminRegistraUnEquipo() throws Exception {
        mvc.perform(post("/api/equipos").header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json("inv-001", "Laptop Dell", null)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.numeroInventario").value("INV-001"))
                .andExpect(jsonPath("$.estado").value("DISPONIBLE"))
                .andExpect(jsonPath("$.categoria.nombre").value("Laptops"))
                .andExpect(jsonPath("$.laboratorio.nombre").value("Lab Redes"))
                .andExpect(jsonPath("$.fotoVersion").doesNotExist());
    }

    @Test
    void noRepiteNumeroDeInventarioNiAceptaPrestadoManual() throws Exception {
        guardar("INV-002", "Proyector", EstadoEquipo.DISPONIBLE);
        mvc.perform(post("/api/equipos").header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json("inv-002", "Otro", null)))
                .andExpect(status().isConflict());
        mvc.perform(post("/api/equipos").header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json("INV-003", "Otro", "PRESTADO")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void unEquipoPrestadoNoCambiaDeEstadoAMano() throws Exception {
        Equipo e = guardar("INV-004", "Kit Arduino", EstadoEquipo.PRESTADO);
        mvc.perform(put("/api/equipos/" + e.getId()).header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json("INV-004", "Kit Arduino", "MANTENIMIENTO")))
                .andExpect(status().isConflict());
    }

    @Test
    void elSolicitanteSoloVeEquiposDisponiblesDeCatalogosActivos() throws Exception {
        guardar("A-1", "Laptop disponible", EstadoEquipo.DISPONIBLE);
        guardar("A-2", "Laptop en mantenimiento", EstadoEquipo.MANTENIMIENTO);

        mvc.perform(get("/api/equipos").header("Authorization", bearer(alumno)))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].nombre").value("Laptop disponible"));
        // Aunque pida otro estado, el catálogo sigue siendo solo de disponibles
        mvc.perform(get("/api/equipos").param("estado", "MANTENIMIENTO").header("Authorization", bearer(alumno)))
                .andExpect(jsonPath("$", hasSize(1)));
        mvc.perform(get("/api/equipos").header("Authorization", bearer(admin)))
                .andExpect(jsonPath("$", hasSize(2)));

        labRedes.setActivo(false);
        mvc.perform(get("/api/equipos").header("Authorization", bearer(alumno)))
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void filtraPorTexto() throws Exception {
        guardar("B-1", "Proyector Epson", EstadoEquipo.DISPONIBLE);
        guardar("B-2", "Laptop HP", EstadoEquipo.DISPONIBLE);
        mvc.perform(get("/api/equipos").param("texto", "epson").header("Authorization", bearer(admin)))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].numeroInventario").value("B-1"));
    }

    @Test
    void soloElSuperAdminModificaYElimina() throws Exception {
        Equipo e = guardar("C-1", "Multímetro", EstadoEquipo.DISPONIBLE);
        mvc.perform(delete("/api/equipos/" + e.getId()).header("Authorization", bearer(encargado)))
                .andExpect(status().isForbidden());
        mvc.perform(delete("/api/equipos/" + e.getId()).header("Authorization", bearer(admin)))
                .andExpect(status().isNoContent());
    }

    @Test
    void elEncargadoPoneEnMantenimientoLosEquiposDeSuLaboratorio() throws Exception {
        Equipo e = guardar("D-1", "Osciloscopio", EstadoEquipo.DISPONIBLE);
        mvc.perform(put("/api/equipos/" + e.getId() + "/estado").header("Authorization", bearer(encargado))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"estado\":\"MANTENIMIENTO\"}"))
                .andExpect(status().isForbidden());

        labRedes.getEncargados().add(encargado);
        laboratorios.save(labRedes);
        mvc.perform(put("/api/equipos/" + e.getId() + "/estado").header("Authorization", bearer(encargado))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"estado\":\"MANTENIMIENTO\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("MANTENIMIENTO"));
        mvc.perform(put("/api/equipos/" + e.getId() + "/estado").header("Authorization", bearer(encargado))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"estado\":\"BAJA\"}"))
                .andExpect(status().isForbidden());
        mvc.perform(put("/api/equipos/" + e.getId() + "/estado").header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"estado\":\"BAJA\"}"))
                .andExpect(jsonPath("$.estado").value("BAJA"));
    }

    @Test
    void nadieCambiaAManoUnEquipoPrestado() throws Exception {
        Equipo e = guardar("D-2", "Laptop", EstadoEquipo.PRESTADO);
        mvc.perform(put("/api/equipos/" + e.getId() + "/estado").header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"estado\":\"DISPONIBLE\"}"))
                .andExpect(status().isConflict());
        mvc.perform(put("/api/equipos/" + e.getId() + "/estado").header("Authorization", bearer(alumno))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"estado\":\"DISPONIBLE\"}"))
                .andExpect(status().isForbidden());
    }

    private String json(String inventario, String nombre, String estado) {
        String campoEstado = estado == null ? "" : ",\"estado\":\"" + estado + "\"";
        return "{\"numeroInventario\":\"%s\",\"nombre\":\"%s\",\"categoriaId\":%d,\"laboratorioId\":%d%s}"
                .formatted(inventario, nombre, laptops.getId(), labRedes.getId(), campoEstado);
    }

    private Equipo guardar(String inventario, String nombre, EstadoEquipo estado) {
        Equipo e = new Equipo();
        e.setNumeroInventario(inventario);
        e.setNombre(nombre);
        e.setEstado(estado);
        e.setCategoria(laptops);
        e.setLaboratorio(labRedes);
        return equipos.save(e);
    }
}
