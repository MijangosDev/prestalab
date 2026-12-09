package com.prestalab.prestamo;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import com.prestalab.equipo.Equipo;
import com.prestalab.laboratorio.Laboratorio;
import com.prestalab.usuario.Usuario;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Solicitud de uno o varios equipos de un mismo laboratorio. */
@Entity
@Table(name = "prestamo")
@Getter
@Setter
@NoArgsConstructor
public class Prestamo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "solicitante_id", nullable = false)
    private Usuario solicitante;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "laboratorio_id", nullable = false)
    private Laboratorio laboratorio;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 20)
    private EstadoPrestamo estado = EstadoPrestamo.SOLICITADO;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private Instant fechaSolicitud;

    /** Fecha y hora en que el solicitante se compromete a devolver. */
    @Column(nullable = false)
    private Instant fechaDevolucionLimite;

    private Instant fechaEntrega;

    private Instant fechaDevolucion;

    /** Encargado que aprobó o rechazó la solicitud. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "atendido_por_id")
    private Usuario atendidoPor;

    /** Para qué se usará el equipo (lo escribe el solicitante). */
    @Column(length = 255)
    private String motivo;

    /** Motivo de rechazo u observaciones del encargado. */
    @Column(length = 500)
    private String observaciones;

    @OneToMany(mappedBy = "prestamo", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<PrestamoEquipo> equipos = new ArrayList<>();

    /** Agrega un equipo al préstamo manteniendo las dos direcciones de la relación. */
    public void agregarEquipo(Equipo equipo) {
        PrestamoEquipo detalle = new PrestamoEquipo();
        detalle.setPrestamo(this);
        detalle.setEquipo(equipo);
        equipos.add(detalle);
    }
}
