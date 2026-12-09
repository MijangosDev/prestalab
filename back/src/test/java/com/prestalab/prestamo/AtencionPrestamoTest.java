package com.prestalab.prestamo;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import com.prestalab.equipo.EstadoEquipo;
import com.prestalab.usuario.Rol;
import com.prestalab.usuario.Usuario;

class AtencionPrestamoTest extends PruebaPrestamos {

    @Test
    void laBandejaMuestraLosPrestamosDeSusLaboratorios() throws Exception {
        solicitarOk(alumno, laptop1);
        Usuario otroEncargado = crearUsuario("Otro Encargado", "otro.enc@prueba.mx", Rol.ENCARGADO);
        mvc.perform(get("/api/prestamos/bandeja").header("Authorization", bearer(encargado)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].estado").value("SOLICITADO"));
        mvc.perform(get("/api/prestamos/bandeja").header("Authorization", bearer(otroEncargado)))
                .andExpect(jsonPath("$", hasSize(0)));
        mvc.perform(get("/api/prestamos/bandeja").param("estado", "ENTREGADO")
                        .header("Authorization", bearer(encargado)))
                .andExpect(jsonPath("$", hasSize(0)));
        mvc.perform(get("/api/prestamos/bandeja").header("Authorization", bearer(alumno)))
                .andExpect(status().isForbidden());
    }

    @Test
    void apruebaYEntregaMarcandoLosEquiposComoPrestados() throws Exception {
        Integer id = solicitarOk(alumno, laptop1, proyector);
        accion(id, "aprobar", encargado)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("APROBADO"))
                .andExpect(jsonPath("$.atendidoPor.nombre").value("Eva Encargada"));
        assertThat(laptop1.getEstado()).isEqualTo(EstadoEquipo.DISPONIBLE);

        accion(id, "entregar", encargado)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("ENTREGADO"))
                .andExpect(jsonPath("$.fechaEntrega").exists());
        assertThat(laptop1.getEstado()).isEqualTo(EstadoEquipo.PRESTADO);
        assertThat(proyector.getEstado()).isEqualTo(EstadoEquipo.PRESTADO);
    }

    @Test
    void noSeEntregaSinAprobarNiSeApruebaDosVeces() throws Exception {
        Integer id = solicitarOk(alumno, laptop1);
        accion(id, "entregar", encargado).andExpect(status().isConflict());
        accion(id, "aprobar", encargado).andExpect(status().isOk());
        accion(id, "aprobar", encargado).andExpect(status().isConflict());
    }

    @Test
    void unEquipoApartadoNoSeApruebaEnOtroPrestamo() throws Exception {
        Usuario otroAlumno = crearUsuario("Otra Alumna", "otra@prueba.mx", Rol.SOLICITANTE);
        Integer primero = solicitarOk(alumno, laptop1);
        Integer segundo = solicitarOk(otroAlumno, laptop1);
        accion(primero, "aprobar", encargado).andExpect(status().isOk());
        accion(segundo, "aprobar", encargado)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje")
                        .value("Alguno de los equipos ya está apartado en otro préstamo aprobado"));
        // Y ya no se puede pedir mientras esté apartado
        solicitar(otroAlumno, enDias(1), laptop1).andExpect(status().isConflict());
    }

    @Test
    void rechazarExigeMotivo() throws Exception {
        Integer id = solicitarOk(alumno, laptop1);
        mvc.perform(put("/api/prestamos/" + id + "/rechazar").header("Authorization", bearer(encargado))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"motivo\":\"\"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(put("/api/prestamos/" + id + "/rechazar").header("Authorization", bearer(encargado))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"motivo\":\"Equipo reservado para clase\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("RECHAZADO"))
                .andExpect(jsonPath("$.observaciones").value("Equipo reservado para clase"));
    }

    @Test
    void unEncargadoNoAtiendeLaboratoriosAjenosPeroElAdminSi() throws Exception {
        Usuario otroEncargado = crearUsuario("Otro Encargado", "otro.enc@prueba.mx", Rol.ENCARGADO);
        Integer id = solicitarOk(alumno, laptop1);
        accion(id, "aprobar", otroEncargado).andExpect(status().isForbidden());
        accion(id, "aprobar", alumno).andExpect(status().isForbidden());
        accion(id, "aprobar", admin).andExpect(status().isOk());
    }

    @Test
    void elSuperAdminConsultaElHistorialFiltrado() throws Exception {
        Integer id = solicitarOk(alumno, laptop1);
        solicitarOk(alumno, laptop2);
        accion(id, "aprobar", encargado).andExpect(status().isOk());
        mvc.perform(get("/api/prestamos").header("Authorization", bearer(admin)))
                .andExpect(jsonPath("$", hasSize(2)));
        mvc.perform(get("/api/prestamos").param("estado", "APROBADO").header("Authorization", bearer(admin)))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(id));
        mvc.perform(get("/api/prestamos").header("Authorization", bearer(encargado)))
                .andExpect(status().isForbidden());
    }

    private org.springframework.test.web.servlet.ResultActions accion(Integer id, String accion, Usuario quien)
            throws Exception {
        return mvc.perform(put("/api/prestamos/" + id + "/" + accion).header("Authorization", bearer(quien)));
    }
}
