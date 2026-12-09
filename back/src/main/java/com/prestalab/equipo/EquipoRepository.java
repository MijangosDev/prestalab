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

    /** Catálogo para el solicitante: filtros opcionales (null = sin filtro). */
    @Query("""
            select e from Equipo e
            where e.estado = :estado
              and (:laboratorioId is null or e.laboratorio.id = :laboratorioId)
              and (:categoriaId is null or e.categoria.id = :categoriaId)
            order by e.nombre
            """)
    List<Equipo> buscar(@Param("estado") EstadoEquipo estado,
                        @Param("laboratorioId") Long laboratorioId,
                        @Param("categoriaId") Long categoriaId);

    long countByEstado(EstadoEquipo estado);
}
