package com.prestalab.usuario;

/** Roles del sistema. */
public enum Rol {
    /** Administra catálogos y usuarios. */
    SUPERADMIN,
    /** Atiende los préstamos de sus laboratorios. */
    ENCARGADO,
    /** Alumno o docente que pide equipo prestado. */
    SOLICITANTE
}
