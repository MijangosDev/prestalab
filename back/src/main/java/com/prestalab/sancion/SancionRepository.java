package com.prestalab.sancion;

import java.time.Instant;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface SancionRepository extends JpaRepository<Sancion, Long> {

    /** true si el usuario tiene una sanción vigente y no puede solicitar. */
    boolean existsByUsuarioIdAndActivaTrueAndFechaFinAfter(Long usuarioId, Instant ahora);

    List<Sancion> findByUsuarioIdOrderByFechaInicioDesc(Long usuarioId);

    /** Si el usuario recibió o registró alguna sanción (para no borrar historial). */
    boolean existsByUsuarioIdOrRegistradaPorId(Long usuarioId, Long registradaPorId);
}
