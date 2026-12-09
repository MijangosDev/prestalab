package com.prestalab.prestamo;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

import com.prestalab.equipo.EstadoEquipo;

class DevolucionPrestamoTest extends PruebaPrestamos {

    @Test
    void flujoCompletoConEquipoDanado() throws Exception {
        Integer id = entregado();
        devolver(id, """
                {"equipos":[{"equipoId":%d,"estado":"BUENO"},{"equipoId":%d,"estado":"DANADO"}],
                 "observaciones":"La pantalla del proyector llegó rayada"}"""
                .formatted(laptop1.getId(), proyector.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("DEVUELTO"))
                .andExpect(jsonPath("$.fechaDevolucion").exists())
                .andExpect(jsonPath("$.atrasado").value(false))
                .andExpect(jsonPath("$.observaciones").value("La pantalla del proyector llegó rayada"))
                .andExpect(jsonPath("$.equipos[?(@.nombre=='Proyector')].estadoDevolucion").value("DANADO"));
        assertThat(laptop1.getEstado()).isEqualTo(EstadoEquipo.DISPONIBLE);
        assertThat(proyector.getEstado()).isEqualTo(EstadoEquipo.MANTENIMIENTO);
    }

    @Test
    void unEquipoPerdidoSeDaDeBaja() throws Exception {
        Integer id = entregado();
        devolver(id, """
                {"equipos":[{"equipoId":%d,"estado":"PERDIDO"},{"equipoId":%d,"estado":"BUENO"}]}"""
                .formatted(laptop1.getId(), proyector.getId()))
                .andExpect(status().isOk());
        assertThat(laptop1.getEstado()).isEqualTo(EstadoEquipo.BAJA);
    }

    @Test
    void exigeElEstadoDeTodosLosEquipos() throws Exception {
        Integer id = entregado();
        devolver(id, "{\"equipos\":[{\"equipoId\":%d,\"estado\":\"BUENO\"}]}".formatted(laptop1.getId()))
                .andExpect(status().isBadRequest());
        devolver(id, """
                {"equipos":[{"equipoId":%d,"estado":"BUENO"},{"equipoId":%d,"estado":"BUENO"}]}"""
                .formatted(laptop1.getId(), laptop2.getId()))
                .andExpect(status().isBadRequest());
    }

    @Test
    void noSeDevuelveLoQueNoSeEntrego() throws Exception {
        Integer id = solicitarOk(alumno, laptop1);
        devolver(id, "{\"equipos\":[{\"equipoId\":%d,\"estado\":\"BUENO\"}]}".formatted(laptop1.getId()))
                .andExpect(status().isConflict());
    }

    @Test
    void marcaComoAtrasadaUnaDevolucionTardia() throws Exception {
        Integer id = entregado();
        Prestamo p = prestamos.findById(id.longValue()).orElseThrow();
        p.setFechaDevolucionLimite(Instant.now().minusSeconds(3600));
        p.setEstado(EstadoPrestamo.VENCIDO);
        devolver(id, """
                {"equipos":[{"equipoId":%d,"estado":"BUENO"},{"equipoId":%d,"estado":"BUENO"}]}"""
                .formatted(laptop1.getId(), proyector.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("DEVUELTO"))
                .andExpect(jsonPath("$.atrasado").value(true));
    }

    /** Préstamo de laptop1 y proyector ya aprobado y entregado. */
    private Integer entregado() throws Exception {
        Integer id = solicitarOk(alumno, laptop1, proyector);
        mvc.perform(put("/api/prestamos/" + id + "/aprobar").header("Authorization", bearer(encargado)))
                .andExpect(status().isOk());
        mvc.perform(put("/api/prestamos/" + id + "/entregar").header("Authorization", bearer(encargado)))
                .andExpect(status().isOk());
        return id;
    }

    private ResultActions devolver(Integer id, String json) throws Exception {
        return mvc.perform(put("/api/prestamos/" + id + "/devolver").header("Authorization", bearer(encargado))
                .contentType(MediaType.APPLICATION_JSON).content(json));
    }
}
