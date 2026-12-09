package com.prestalab.sancion;

import java.time.Instant;
import java.util.Collection;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SancionRepository extends JpaRepository<Sancion, Long> {

    /** true si el usuario tiene una sanción vigente y no puede solicitar. */
    boolean existsByUsuarioIdAndActivaTrueAndFechaFinAfter(Long usuarioId, Instant ahora);

    List<Sancion> findByUsuarioIdOrderByFechaInicioDesc(Long usuarioId);

    List<Sancion> findAllByOrderByFechaInicioDesc();

    List<Sancion> findByPrestamoLaboratorioIdInOrderByFechaInicioDesc(Collection<Long> laboratorioIds);

    /** Si el préstamo ya tiene una sanción activa (para no duplicar). */
    boolean existsByPrestamoIdAndActivaTrue(Long prestamoId);

    /** Si el usuario recibió o registró alguna sanción (para no borrar historial). */
    boolean existsByUsuarioIdOrRegistradaPorId(Long usuarioId, Long registradaPorId);

    /** Sanciones vigentes; con todos=false solo las de préstamos de esos laboratorios. */
    @Query("""
            select count(s) from Sancion s
            where s.activa = true and s.fechaFin > :ahora
              and (:todos = true or s.prestamo.laboratorio.id in :laboratorioIds)
            """)
    long contarVigentes(@Param("ahora") Instant ahora, @Param("todos") boolean todos,
                        @Param("laboratorioIds") Collection<Long> laboratorioIds);
}
