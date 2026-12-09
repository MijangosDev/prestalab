package com.prestalab.usuario;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

    Optional<Usuario> findByCorreoIgnoreCase(String correo);

    boolean existsByCorreoIgnoreCase(String correo);

    boolean existsByMatricula(String matricula);

    boolean existsByRol(Rol rol);

    List<Usuario> findByRolOrderByNombreAsc(Rol rol);
}
