package com.prestalab.sancion;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

import com.jayway.jsonpath.JsonPath;
import com.prestalab.PruebaIntegracion;
import com.prestalab.categoria.Categoria;
import com.prestalab.categoria.CategoriaRepository;
import com.prestalab.equipo.Equipo;
import com.prestalab.equipo.EquipoRepository;
import com.prestalab.laboratorio.Laboratorio;
import com.prestalab.laboratorio.LaboratorioRepository;
import com.prestalab.prestamo.EstadoPrestamo;
import com.prestalab.prestamo.Prestamo;
import com.prestalab.prestamo.PrestamoRepository;
import com.prestalab.usuario.Rol;
import com.prestalab.usuario.Usuario;

class SancionControllerTest extends PruebaIntegracion {

    @Autowired
    private CategoriaRepository categorias;

    @Autowired
    private LaboratorioRepository laboratorios;

    @Autowired
    private EquipoRepository equipos;

    @Autowired
    private PrestamoRepository prestamos;

    private Laboratorio lab;
    private Equipo equipo;

    @BeforeEach
    void datos() {
        Categoria c = new Categoria();
        c.setNombre("Kits");
        categorias.save(c);
        lab = new Laboratorio();
        lab.setNombre("Lab Electrónica");
        lab.setEdificio("D2");
        lab.getEncargados().add(encargado);
        laboratorios.save(lab);
        equipo = new Equipo();
        equipo.setNumeroInventario("KIT-1");
        equipo.setNombre("Kit Arduino");
        equipo.setCategoria(c);
        equipo.setLaboratorio(lab);
        equipos.save(equipo);
    }

    @Test
    void elEncargadoSancionaYElAlumnoYaNoPuedePedir() throws Exception {
        Prestamo p = prestamo(EstadoPrestamo.DEVUELTO);
        sancionar(encargado, p, "RETRASO", 3)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.usuario.nombre").value("Alan Alumno"))
                .andExpect(jsonPath("$.laboratorio.nombre").value("Lab Electrónica"))
                .andExpect(jsonPath("$.vigente").value(true))
                .andExpect(jsonPath("$.registradaPor.nombre").value("Eva Encargada"));

        mvc.perform(get("/api/sanciones/mias").header("Authorization", bearer(alumno)))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].tipo").value("RETRASO"));

        mvc.perform(post("/api/prestamos").header("Authorization", bearer(alumno))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"equipoIds\":[%d],\"fechaDevolucionLimite\":\"%s\"}"
                                .formatted(equipo.getId(), Instant.now().plusSeconds(86_400))))
                .andExpect(status().isConflict());
    }

    @Test
    void alLevantarlaPuedeVolverAPedir() throws Exception {
        Integer id = JsonPath.read(sancionar(encargado, prestamo(EstadoPrestamo.DEVUELTO), "DANO", 10)
                .andReturn().getResponse().getContentAsString(), "$.id");
        mvc.perform(put("/api/sanciones/" + id + "/levantar").header("Authorization", bearer(encargado)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.activa").value(false))
                .andExpect(jsonPath("$.vigente").value(false));
        mvc.perform(post("/api/prestamos").header("Authorization", bearer(alumno))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"equipoIds\":[%d],\"fechaDevolucionLimite\":\"%s\"}"
                                .formatted(equipo.getId(), Instant.now().plusSeconds(86_400))))
                .andExpect(status().isCreated());
    }

    @Test
    void noSeSancionaUnaSolicitudNiDosVecesElMismoPrestamo() throws Exception {
        sancionar(encargado, prestamo(EstadoPrestamo.SOLICITADO), "RETRASO", 1)
                .andExpect(status().isConflict());
        Prestamo devuelto = prestamo(EstadoPrestamo.DEVUELTO);
        sancionar(encargado, devuelto, "RETRASO", 1).andExpect(status().isCreated());
        sancionar(encargado, devuelto, "DANO", 1).andExpect(status().isConflict());
    }

    @Test
    void validaDiasYPermisos() throws Exception {
        Prestamo p = prestamo(EstadoPrestamo.DEVUELTO);
        sancionar(encargado, p, "RETRASO", 0)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.dias").value("Mínimo 1 día"));
        Usuario otroEncargado = crearUsuario("Otro", "otro.enc@prueba.mx", Rol.ENCARGADO);
        sancionar(otroEncargado, p, "RETRASO", 2).andExpect(status().isForbidden());
        sancionar(alumno, p, "RETRASO", 2).andExpect(status().isForbidden());
        sancionar(admin, p, "RETRASO", 2).andExpect(status().isCreated());
    }

    @Test
    void listadoDeVigentesPorLaboratorio() throws Exception {
        sancionar(encargado, prestamo(EstadoPrestamo.DEVUELTO), "PERDIDA", 30);
        Usuario otroEncargado = crearUsuario("Otro", "otro.enc@prueba.mx", Rol.ENCARGADO);
        mvc.perform(get("/api/sanciones").param("vigentes", "true").header("Authorization", bearer(encargado)))
                .andExpect(jsonPath("$", hasSize(1)));
        mvc.perform(get("/api/sanciones").header("Authorization", bearer(otroEncargado)))
                .andExpect(jsonPath("$", hasSize(0)));
        mvc.perform(get("/api/sanciones").header("Authorization", bearer(admin)))
                .andExpect(jsonPath("$", hasSize(1)));
    }

    private Prestamo prestamo(EstadoPrestamo estado) {
        Prestamo p = new Prestamo();
        p.setSolicitante(alumno);
        p.setLaboratorio(lab);
        p.setEstado(estado);
        p.setFechaDevolucionLimite(Instant.now().minusSeconds(3600));
        p.agregarEquipo(equipo);
        return prestamos.save(p);
    }

    private ResultActions sancionar(Usuario quien, Prestamo p, String tipo, int dias) throws Exception {
        return mvc.perform(post("/api/sanciones").header("Authorization", bearer(quien))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"prestamoId\":%d,\"tipo\":\"%s\",\"motivo\":\"Entregó tarde\",\"dias\":%d}"
                        .formatted(p.getId(), tipo, dias)));
    }
}
