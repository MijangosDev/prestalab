package com.prestalab.sancion;

import java.time.Instant;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import com.prestalab.prestamo.Prestamo;
import com.prestalab.usuario.Usuario;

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
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Sanción a un usuario por retraso, daño o pérdida. Mientras esté vigente
 * (activa y antes de fechaFin) el usuario no puede solicitar préstamos.
 */
@Entity
@Table(name = "sancion")
@Getter
@Setter
@NoArgsConstructor
public class Sancion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    /** Préstamo que originó la sanción (opcional). */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "prestamo_id")
    private Prestamo prestamo;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 20)
    private TipoSancion tipo;

    @Column(nullable = false, length = 500)
    private String motivo;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private Instant fechaInicio;

    @Column(nullable = false)
    private Instant fechaFin;

    /** Permite levantar la sanción antes de tiempo. */
    @Column(nullable = false)
    private boolean activa = true;

    /** Encargado que la registró. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "registrada_por_id")
    private Usuario registradaPor;
}
