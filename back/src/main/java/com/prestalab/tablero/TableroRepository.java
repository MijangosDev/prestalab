package com.prestalab.tablero;

import java.time.Instant;
import java.util.Collection;
import java.util.List;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import com.prestalab.prestamo.Prestamo;

/**
 * Consultas de resumen. Con todos=false se limitan a los laboratorios indicados
 * (la lista nunca debe ir vacía: el servicio manda un id inexistente si no hay).
 */
public interface TableroRepository extends Repository<Prestamo, Long> {

    @Query("""
            select p.estado, count(p) from Prestamo p
            where (:todos = true or p.laboratorio.id in :labs)
            group by p.estado
            """)
    List<Object[]> prestamosPorEstado(@Param("todos") boolean todos, @Param("labs") Collection<Long> labs);

    @Query("""
            select e.estado, count(e) from Equipo e
            where (:todos = true or e.laboratorio.id in :labs)
            group by e.estado
            """)
    List<Object[]> equiposPorEstado(@Param("todos") boolean todos, @Param("labs") Collection<Long> labs);

    /** Equipos con más préstamos (sin contar rechazados ni cancelados). */
    @Query("""
            select e.id, e.nombre, e.numeroInventario, count(pe) from PrestamoEquipo pe
              join pe.equipo e
              join pe.prestamo p
            where p.estado not in (com.prestalab.prestamo.EstadoPrestamo.RECHAZADO,
                                   com.prestalab.prestamo.EstadoPrestamo.CANCELADO)
              and (:todos = true or p.laboratorio.id in :labs)
            group by e.id, e.nombre, e.numeroInventario
            order by count(pe) desc, e.nombre
            """)
    List<Object[]> masPedidos(@Param("todos") boolean todos, @Param("labs") Collection<Long> labs,
                              Pageable pagina);

    /** Préstamos entregados cuya fecha límite cae en el intervalo. */
    @Query("""
            select p from Prestamo p
            where p.estado = com.prestalab.prestamo.EstadoPrestamo.ENTREGADO
              and p.fechaDevolucionLimite >= :desde and p.fechaDevolucionLimite < :hasta
              and (:todos = true or p.laboratorio.id in :labs)
            order by p.fechaDevolucionLimite
            """)
    List<Prestamo> porVencer(@Param("desde") Instant desde, @Param("hasta") Instant hasta,
                             @Param("todos") boolean todos, @Param("labs") Collection<Long> labs);
}
