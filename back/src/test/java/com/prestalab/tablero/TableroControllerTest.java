package com.prestalab.tablero;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import com.prestalab.PruebaIntegracion;
import com.prestalab.categoria.Categoria;
import com.prestalab.categoria.CategoriaRepository;
import com.prestalab.equipo.Equipo;
import com.prestalab.equipo.EquipoRepository;
import com.prestalab.equipo.EstadoEquipo;
import com.prestalab.laboratorio.Laboratorio;
import com.prestalab.laboratorio.LaboratorioRepository;
import com.prestalab.prestamo.EstadoPrestamo;
import com.prestalab.prestamo.Prestamo;
import com.prestalab.prestamo.PrestamoRepository;

class TableroControllerTest extends PruebaIntegracion {

    @Autowired
    private CategoriaRepository categorias;

    @Autowired
    private LaboratorioRepository laboratorios;

    @Autowired
    private EquipoRepository equipos;

    @Autowired
    private PrestamoRepository prestamos;

    private Categoria cat;
    private Laboratorio labPropio;
    private Laboratorio labAjeno;

    @BeforeEach
    void datos() {
        cat = new Categoria();
        cat.setNombre("Laptops");
        categorias.save(cat);
        labPropio = lab("Lab Redes", true);
        labAjeno = lab("Lab Química", false);

        Equipo laptop = equipo("L-1", "Laptop", labPropio, EstadoEquipo.PRESTADO);
        Equipo proyector = equipo("P-1", "Proyector", labPropio, EstadoEquipo.DISPONIBLE);
        equipo("M-1", "Microscopio", labAjeno, EstadoEquipo.MANTENIMIENTO);

        prestamo(labPropio, EstadoPrestamo.ENTREGADO, 3600, laptop);      // vence en 1 h
        prestamo(labPropio, EstadoPrestamo.DEVUELTO, -3600, laptop);
        prestamo(labPropio, EstadoPrestamo.SOLICITADO, 86_400 * 3, proyector);
        prestamo(labPropio, EstadoPrestamo.CANCELADO, 86_400, proyector);  // no cuenta como pedido
    }

    @Test
    void elEncargadoVeSoloSusLaboratorios() throws Exception {
        mvc.perform(get("/api/tablero").header("Authorization", bearer(encargado)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.prestamos.ENTREGADO").value(1))
                .andExpect(jsonPath("$.prestamos.SOLICITADO").value(1))
                .andExpect(jsonPath("$.prestamos.VENCIDO").value(0))
                .andExpect(jsonPath("$.equipos.PRESTADO").value(1))
                .andExpect(jsonPath("$.equipos.MANTENIMIENTO").value(0))
                .andExpect(jsonPath("$.masPedidos[0].nombre").value("Laptop"))
                .andExpect(jsonPath("$.masPedidos[0].veces").value(2))
                .andExpect(jsonPath("$.masPedidos[1].veces").value(1))
                .andExpect(jsonPath("$.porVencer", hasSize(1)))
                .andExpect(jsonPath("$.porVencer[0].solicitante").value("Alan Alumno"));
    }

    @Test
    void elSuperAdminVeTodoElSistema() throws Exception {
        mvc.perform(get("/api/tablero").header("Authorization", bearer(admin)))
                .andExpect(jsonPath("$.equipos.MANTENIMIENTO").value(1))
                .andExpect(jsonPath("$.equipos.DISPONIBLE").value(1))
                .andExpect(jsonPath("$.sancionesVigentes").value(0));
    }

    @Test
    void unEncargadoSinLaboratoriosVeCeros() throws Exception {
        labPropio.getEncargados().clear();
        mvc.perform(get("/api/tablero").header("Authorization", bearer(encargado)))
                .andExpect(jsonPath("$.prestamos.ENTREGADO").value(0))
                .andExpect(jsonPath("$.masPedidos", hasSize(0)));
    }

    @Test
    void elSolicitanteNoTieneTablero() throws Exception {
        mvc.perform(get("/api/tablero").header("Authorization", bearer(alumno)))
                .andExpect(status().isForbidden());
    }

    private Laboratorio lab(String nombre, boolean conEncargado) {
        Laboratorio l = new Laboratorio();
        l.setNombre(nombre);
        l.setEdificio("D1");
        if (conEncargado) {
            l.getEncargados().add(encargado);
        }
        return laboratorios.save(l);
    }

    private Equipo equipo(String inv, String nombre, Laboratorio l, EstadoEquipo estado) {
        Equipo e = new Equipo();
        e.setNumeroInventario(inv);
        e.setNombre(nombre);
        e.setEstado(estado);
        e.setCategoria(cat);
        e.setLaboratorio(l);
        return equipos.save(e);
    }

    private void prestamo(Laboratorio l, EstadoPrestamo estado, long segundosParaLimite, Equipo e) {
        Prestamo p = new Prestamo();
        p.setSolicitante(alumno);
        p.setLaboratorio(l);
        p.setEstado(estado);
        p.setFechaDevolucionLimite(Instant.now().plusSeconds(segundosParaLimite));
        p.agregarEquipo(e);
        prestamos.save(p);
    }
}
