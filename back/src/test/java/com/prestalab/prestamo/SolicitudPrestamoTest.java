package com.prestalab.prestamo;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import com.prestalab.equipo.Equipo;
import com.prestalab.equipo.EstadoEquipo;
import com.prestalab.laboratorio.Laboratorio;
import com.prestalab.sancion.Sancion;
import com.prestalab.sancion.SancionRepository;
import com.prestalab.sancion.TipoSancion;
import com.prestalab.usuario.Rol;
import com.prestalab.usuario.Usuario;

class SolicitudPrestamoTest extends PruebaPrestamos {

    @Autowired
    private SancionRepository sanciones;

    @Test
    void elAlumnoSolicitaVariosEquipos() throws Exception {
        solicitar(alumno, enDias(2), laptop1, proyector)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.estado").value("SOLICITADO"))
                .andExpect(jsonPath("$.laboratorio.nombre").value("Lab Redes"))
                .andExpect(jsonPath("$.solicitante.correo").value("alumno@prueba.mx"))
                .andExpect(jsonPath("$.equipos", hasSize(2)))
                .andExpect(jsonPath("$.motivo").value("Práctica de redes"))
                .andExpect(jsonPath("$.atrasado").value(false));
    }

    @Test
    void rechazaFechasFueraDelPlazo() throws Exception {
        solicitar(alumno, Instant.now().minusSeconds(60).toString(), laptop1)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.fechaDevolucionLimite").exists());
        solicitar(alumno, enDias(20), laptop1)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("El préstamo no puede durar más de 14 días"));
    }

    @Test
    void soloEquiposDisponiblesYDeUnMismoLaboratorio() throws Exception {
        laptop2.setEstado(EstadoEquipo.MANTENIMIENTO);
        solicitar(alumno, enDias(1), laptop2)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value("El equipo Laptop 2 no está disponible"));

        Laboratorio otro = new Laboratorio();
        otro.setNombre("Lab Física");
        otro.setEdificio("D1");
        laboratorios.save(otro);
        Equipo ajeno = equipo("FIS-1", "Osciloscopio", otro);
        solicitar(alumno, enDias(1), laptop1, ajeno)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("Todos los equipos deben ser del mismo laboratorio"));
    }

    @Test
    void conSancionVigenteNoPuedePedir() throws Exception {
        Sancion s = new Sancion();
        s.setUsuario(alumno);
        s.setTipo(TipoSancion.RETRASO);
        s.setMotivo("Devolvió tarde");
        s.setFechaFin(Instant.now().plusSeconds(86_400));
        sanciones.save(s);
        solicitar(alumno, enDias(1), laptop1)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje")
                        .value("Tienes una sanción vigente. No puedes pedir préstamos hasta que termine"));
    }

    @Test
    void limiteDePrestamosAbiertos() throws Exception {
        for (int i = 0; i < ReglasPrestamo.MAX_ACTIVOS; i++) {
            solicitarOk(alumno, laptop1);
        }
        solicitar(alumno, enDias(1), laptop2).andExpect(status().isConflict());
    }

    @Test
    void soloLosSolicitantesPiden() throws Exception {
        solicitar(encargado, enDias(1), laptop1).andExpect(status().isForbidden());
        solicitar(admin, enDias(1), laptop1).andExpect(status().isForbidden());
    }

    @Test
    void misPrestamosSoloMuestraLosPropios() throws Exception {
        Usuario otroAlumno = crearUsuario("Otra Alumna", "otra@prueba.mx", Rol.SOLICITANTE);
        solicitarOk(alumno, laptop1);
        solicitarOk(otroAlumno, laptop2);
        mvc.perform(get("/api/prestamos/mios").header("Authorization", bearer(alumno)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].equipos[0].nombre").value("Laptop 1"));
    }

    @Test
    void cancelaSuSolicitudPeroNoLaDeOtro() throws Exception {
        Usuario otroAlumno = crearUsuario("Otra Alumna", "otra@prueba.mx", Rol.SOLICITANTE);
        Integer id = solicitarOk(alumno, laptop1);
        mvc.perform(put("/api/prestamos/" + id + "/cancelar").header("Authorization", bearer(otroAlumno)))
                .andExpect(status().isForbidden());
        mvc.perform(put("/api/prestamos/" + id + "/cancelar").header("Authorization", bearer(alumno)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("CANCELADO"));
        // Ya cancelado no se puede volver a cancelar
        mvc.perform(put("/api/prestamos/" + id + "/cancelar").header("Authorization", bearer(alumno)))
                .andExpect(status().isConflict());
    }

    @Test
    void elDetalleLoVenDuenoEncargadoYAdminPeroNoOtros() throws Exception {
        Usuario otroAlumno = crearUsuario("Otra Alumna", "otra@prueba.mx", Rol.SOLICITANTE);
        Usuario otroEncargado = crearUsuario("Otro Encargado", "otro.enc@prueba.mx", Rol.ENCARGADO);
        Integer id = solicitarOk(alumno, laptop1);
        for (Usuario u : new Usuario[] {alumno, encargado, admin}) {
            mvc.perform(get("/api/prestamos/" + id).header("Authorization", bearer(u)))
                    .andExpect(status().isOk());
        }
        for (Usuario u : new Usuario[] {otroAlumno, otroEncargado}) {
            mvc.perform(get("/api/prestamos/" + id).header("Authorization", bearer(u)))
                    .andExpect(status().isForbidden());
        }
    }
}
