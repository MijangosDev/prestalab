package com.prestalab.laboratorio;

import java.util.HashSet;
import java.util.Set;

import com.prestalab.usuario.Usuario;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "laboratorio")
@Getter
@Setter
@NoArgsConstructor
public class Laboratorio {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 100)
    private String nombre;

    @Column(nullable = false, length = 60)
    private String edificio;

    @Column(length = 150)
    private String ubicacion;

    @Column(nullable = false)
    private boolean activo = true;

    /** Usuarios con rol ENCARGADO que atienden este laboratorio. */
    @ManyToMany
    @JoinTable(
            name = "laboratorio_encargado",
            joinColumns = @JoinColumn(name = "laboratorio_id"),
            inverseJoinColumns = @JoinColumn(name = "usuario_id"))
    private Set<Usuario> encargados = new HashSet<>();
}
