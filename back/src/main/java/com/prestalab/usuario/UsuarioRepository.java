package com.prestalab.usuario;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

    Optional<Usuario> findByCorreoIgnoreCase(String correo);

    boolean existsByCorreoIgnoreCase(String correo);

    boolean existsByCorreoIgnoreCaseAndIdNot(String correo, Long id);

    boolean existsByMatricula(String matricula);

    boolean existsByMatriculaAndIdNot(String matricula, Long id);

    boolean existsByRol(Rol rol);

    long countByRolAndActivoTrue(Rol rol);

    List<Usuario> findByRolOrderByNombreAsc(Rol rol);

    /** Búsqueda del SuperAdmin; cada filtro es opcional (null = sin filtro). */
    @Query("""
            select u from Usuario u
            where (:rol is null or u.rol = :rol)
              and (:activo is null or u.activo = :activo)
              and (:patron is null
                   or lower(u.nombre) like :patron
                   or lower(u.correo) like :patron
                   or lower(u.matricula) like :patron)
            order by u.nombre
            """)
    List<Usuario> buscar(@Param("rol") Rol rol, @Param("activo") Boolean activo,
                         @Param("patron") String patron);
}
