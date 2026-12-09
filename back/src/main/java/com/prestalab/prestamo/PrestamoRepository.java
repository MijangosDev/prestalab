package com.prestalab.prestamo;

import java.time.Instant;
import java.util.Collection;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PrestamoRepository extends JpaRepository<Prestamo, Long> {

    /** "Mis préstamos" del solicitante. */
    List<Prestamo> findBySolicitanteIdOrderByFechaSolicitudDescIdDesc(Long solicitanteId);

    /** Bandeja del encargado: préstamos de sus laboratorios en ciertos estados. */
    List<Prestamo> findByLaboratorioIdInAndEstadoInOrderByFechaDevolucionLimiteAsc(
            Collection<Long> laboratorioIds, Collection<EstadoPrestamo> estados);

    List<Prestamo> findByEstadoInOrderByFechaDevolucionLimiteAsc(Collection<EstadoPrestamo> estados);

    /** Listado general del SuperAdmin con filtros opcionales. */
    @Query("""
            select p from Prestamo p
            where (:estado is null or p.estado = :estado)
              and (:laboratorioId is null or p.laboratorio.id = :laboratorioId)
            order by p.fechaSolicitud desc, p.id desc
            """)
    List<Prestamo> buscar(@Param("estado") EstadoPrestamo estado, @Param("laboratorioId") Long laboratorioId);

    /** Préstamos en ciertos estados cuya fecha límite ya pasó. */
    List<Prestamo> findByEstadoInAndFechaDevolucionLimiteBefore(Collection<EstadoPrestamo> estados, Instant ahora);

    long countByEstado(EstadoPrestamo estado);

    long countBySolicitanteIdAndEstadoIn(Long solicitanteId, Collection<EstadoPrestamo> estados);

    boolean existsBySolicitanteIdAndEstado(Long solicitanteId, EstadoPrestamo estado);

    /** Si alguno de los equipos ya está apartado en otro préstamo aprobado. */
    @Query("""
            select count(pe) > 0 from PrestamoEquipo pe
            where pe.equipo.id in :equipoIds
              and pe.prestamo.estado = com.prestalab.prestamo.EstadoPrestamo.APROBADO
              and pe.prestamo.id <> :excluirPrestamoId
            """)
    boolean algunoApartado(@Param("equipoIds") Collection<Long> equipoIds,
                           @Param("excluirPrestamoId") Long excluirPrestamoId);

    boolean existsByLaboratorioId(Long laboratorioId);

    /** Si el equipo aparece en algún préstamo (para no borrar historial). */
    boolean existsByEquipos_Equipo_Id(Long equipoId);

    /** Si el usuario pidió o atendió algún préstamo (para no borrar historial). */
    boolean existsBySolicitanteIdOrAtendidoPorId(Long solicitanteId, Long atendidoPorId);
}
