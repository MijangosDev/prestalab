package com.prestalab.prestamo;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import com.prestalab.equipo.Equipo;

class RevisionVencidosTest extends PruebaPrestamos {

    @Autowired
    private RevisionVencidos revision;

    @Test
    void marcaVencidosYCancelaSolicitudesExpiradas() {
        Prestamo entregadoTarde = prestamo(EstadoPrestamo.ENTREGADO, -60, laptop1);
        Prestamo entregadoATiempo = prestamo(EstadoPrestamo.ENTREGADO, 3600, laptop2);
        Prestamo solicitadoExpirado = prestamo(EstadoPrestamo.SOLICITADO, -60, proyector);
        Prestamo aprobadoExpirado = prestamo(EstadoPrestamo.APROBADO, -60, proyector);

        RevisionVencidos.Resultado r = revision.revisar();

        assertThat(r.vencidos()).isEqualTo(1);
        assertThat(r.cancelados()).isEqualTo(2);
        assertThat(entregadoTarde.getEstado()).isEqualTo(EstadoPrestamo.VENCIDO);
        assertThat(entregadoATiempo.getEstado()).isEqualTo(EstadoPrestamo.ENTREGADO);
        assertThat(solicitadoExpirado.getEstado()).isEqualTo(EstadoPrestamo.CANCELADO);
        assertThat(aprobadoExpirado.getObservaciones()).isEqualTo(RevisionVencidos.NOTA_EXPIRADO);
    }

    @Test
    void conUnPrestamoVencidoNoPuedePedirOtro() throws Exception {
        prestamo(EstadoPrestamo.ENTREGADO, -60, laptop1);
        revision.revisar();
        solicitar(alumno, enDias(1), laptop2).andExpect(status().isConflict());
    }

    private Prestamo prestamo(EstadoPrestamo estado, long segundosParaLimite, Equipo equipo) {
        Prestamo p = new Prestamo();
        p.setSolicitante(alumno);
        p.setLaboratorio(labRedes);
        p.setEstado(estado);
        p.setFechaDevolucionLimite(Instant.now().plusSeconds(segundosParaLimite));
        p.agregarEquipo(equipo);
        return prestamos.save(p);
    }
}
