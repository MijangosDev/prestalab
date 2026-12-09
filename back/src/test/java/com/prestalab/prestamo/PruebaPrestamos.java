package com.prestalab.prestamo;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Duration;
import java.time.Instant;
import java.util.Arrays;
import java.util.stream.Collectors;

import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

import com.jayway.jsonpath.JsonPath;
import com.prestalab.PruebaIntegracion;
import com.prestalab.categoria.Categoria;
import com.prestalab.categoria.CategoriaRepository;
import com.prestalab.equipo.Equipo;
import com.prestalab.equipo.EquipoRepository;
import com.prestalab.equipo.EstadoEquipo;
import com.prestalab.laboratorio.Laboratorio;
import com.prestalab.laboratorio.LaboratorioRepository;
import com.prestalab.usuario.Usuario;

/** Datos comunes de las pruebas de préstamos: un laboratorio con encargado y tres equipos. */
abstract class PruebaPrestamos extends PruebaIntegracion {

    @Autowired
    protected CategoriaRepository categorias;

    @Autowired
    protected LaboratorioRepository laboratorios;

    @Autowired
    protected EquipoRepository equipos;

    @Autowired
    protected PrestamoRepository prestamos;

    protected Categoria laptops;
    protected Laboratorio labRedes;
    protected Equipo laptop1;
    protected Equipo laptop2;
    protected Equipo proyector;

    @BeforeEach
    void datosDePrestamos() {
        laptops = new Categoria();
        laptops.setNombre("Laptops");
        categorias.save(laptops);

        labRedes = new Laboratorio();
        labRedes.setNombre("Lab Redes");
        labRedes.setEdificio("D3");
        labRedes.getEncargados().add(encargado);
        laboratorios.save(labRedes);

        laptop1 = equipo("LAP-1", "Laptop 1", labRedes);
        laptop2 = equipo("LAP-2", "Laptop 2", labRedes);
        proyector = equipo("PRO-1", "Proyector", labRedes);
    }

    protected Equipo equipo(String inventario, String nombre, Laboratorio lab) {
        Equipo e = new Equipo();
        e.setNumeroInventario(inventario);
        e.setNombre(nombre);
        e.setEstado(EstadoEquipo.DISPONIBLE);
        e.setCategoria(laptops);
        e.setLaboratorio(lab);
        return equipos.save(e);
    }

    protected static String enDias(long dias) {
        return Instant.now().plus(Duration.ofDays(dias)).toString();
    }

    protected ResultActions solicitar(Usuario quien, String fecha, Equipo... lista) throws Exception {
        String ids = Arrays.stream(lista).map(e -> e.getId().toString()).collect(Collectors.joining(","));
        return mvc.perform(post("/api/prestamos").header("Authorization", bearer(quien))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"equipoIds\":[%s],\"fechaDevolucionLimite\":\"%s\",\"motivo\":\"Práctica de redes\"}"
                        .formatted(ids, fecha)));
    }

    /** Solicita y devuelve el id del préstamo creado. */
    protected Integer solicitarOk(Usuario quien, Equipo... lista) throws Exception {
        String json = solicitar(quien, enDias(2), lista)
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(json, "$.id");
    }
}
