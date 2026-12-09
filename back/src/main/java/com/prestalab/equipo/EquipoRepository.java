package com.prestalab.equipo;

import java.util.Collection;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface EquipoRepository extends JpaRepository<Equipo, Long> {

    boolean existsByNumeroInventarioIgnoreCase(String numeroInventario);

    boolean existsByNumeroInventarioIgnoreCaseAndIdNot(String numeroInventario, Long id);

    boolean existsByCategoriaId(Long categoriaId);

    boolean existsByLaboratorioId(Long laboratorioId);

    List<Equipo> findByLaboratorioIdInOrderByNombreAsc(Collection<Long> laboratorioIds);

    /**
     * Búsqueda con filtros opcionales (null = sin filtro). Con soloActivos=true
     * se excluyen equipos de laboratorios o categorías desactivados.
     */
    @Query("""
            select e from Equipo e
              join fetch e.categoria c
              join fetch e.laboratorio l
            where (:estado is null or e.estado = :estado)
              and (:laboratorioId is null or l.id = :laboratorioId)
              and (:categoriaId is null or c.id = :categoriaId)
              and (:patron is null
                   or lower(e.nombre) like :patron
                   or lower(e.numeroInventario) like :patron)
              and (:soloActivos = false or (l.activo = true and c.activo = true))
            order by e.nombre
            """)
    List<Equipo> buscar(@Param("estado") EstadoEquipo estado,
                        @Param("laboratorioId") Long laboratorioId,
                        @Param("categoriaId") Long categoriaId,
                        @Param("patron") String patron,
                        @Param("soloActivos") boolean soloActivos);

    long countByEstado(EstadoEquipo estado);
}
