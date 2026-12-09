package com.prestalab.laboratorio;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface LaboratorioRepository extends JpaRepository<Laboratorio, Long> {

    boolean existsByNombreIgnoreCase(String nombre);

    boolean existsByNombreIgnoreCaseAndIdNot(String nombre, Long id);

    List<Laboratorio> findAllByOrderByNombreAsc();

    List<Laboratorio> findByActivoTrueOrderByNombreAsc();

    /** Laboratorios que atiende un encargado. */
    List<Laboratorio> findByEncargados_IdOrderByNombreAsc(Long usuarioId);
}
