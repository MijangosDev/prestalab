package com.prestalab.equipo;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;

import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.prestalab.categoria.Categoria;
import com.prestalab.categoria.CategoriaRepository;
import com.prestalab.comun.ConflictoException;
import com.prestalab.comun.NoEncontradoException;
import com.prestalab.comun.SolicitudInvalidaException;
import com.prestalab.comun.Textos;
import com.prestalab.laboratorio.Laboratorio;
import com.prestalab.laboratorio.LaboratorioRepository;
import com.prestalab.prestamo.PrestamoRepository;
import com.prestalab.usuario.Rol;

@Service
@Transactional
public class EquipoService {

    private final EquipoRepository equipos;
    private final CategoriaRepository categorias;
    private final LaboratorioRepository laboratorios;
    private final PrestamoRepository prestamos;
    private final AlmacenFotos fotos;

    public EquipoService(EquipoRepository equipos, CategoriaRepository categorias,
            LaboratorioRepository laboratorios, PrestamoRepository prestamos, AlmacenFotos fotos) {
        this.equipos = equipos;
        this.categorias = categorias;
        this.laboratorios = laboratorios;
        this.prestamos = prestamos;
        this.fotos = fotos;
    }

    /**
     * @param catalogo true para el solicitante: solo equipos disponibles de
     *                 laboratorios y categorías activos.
     */
    @Transactional(readOnly = true)
    public List<EquipoResponse> buscar(EstadoEquipo estado, Long laboratorioId, Long categoriaId,
            String texto, boolean catalogo) {
        String t = Textos.limpioONull(texto);
        String patron = t == null ? null : "%" + t.toLowerCase(Locale.ROOT) + "%";
        EstadoEquipo filtroEstado = catalogo ? EstadoEquipo.DISPONIBLE : estado;
        return equipos.buscar(filtroEstado, laboratorioId, categoriaId, patron, catalogo).stream()
                .map(EquipoResponse::de).toList();
    }

    @Transactional(readOnly = true)
    public EquipoResponse obtener(Long id) {
        return EquipoResponse.de(buscar(id));
    }

    public EquipoResponse crear(EquipoRequest datos) {
        String inventario = datos.numeroInventario().trim().toUpperCase(Locale.ROOT);
        if (equipos.existsByNumeroInventarioIgnoreCase(inventario)) {
            throw new ConflictoException("Ya hay un equipo con el número de inventario " + inventario);
        }
        EstadoEquipo estado = datos.estado() == null ? EstadoEquipo.DISPONIBLE : datos.estado();
        if (estado == EstadoEquipo.PRESTADO) {
            throw new SolicitudInvalidaException("El estado PRESTADO solo se asigna al entregar un préstamo");
        }
        Equipo e = new Equipo();
        e.setNumeroInventario(inventario);
        e.setEstado(estado);
        aplicar(e, datos);
        return EquipoResponse.de(equipos.save(e));
    }

    public EquipoResponse actualizar(Long id, EquipoRequest datos) {
        Equipo e = buscar(id);
        String inventario = datos.numeroInventario().trim().toUpperCase(Locale.ROOT);
        if (equipos.existsByNumeroInventarioIgnoreCaseAndIdNot(inventario, id)) {
            throw new ConflictoException("Ya hay un equipo con el número de inventario " + inventario);
        }
        if (datos.estado() != null && datos.estado() != e.getEstado()) {
            cambiarEstado(e, datos.estado());
        }
        if (e.getEstado() == EstadoEquipo.PRESTADO
                && !e.getLaboratorio().getId().equals(datos.laboratorioId())) {
            throw new ConflictoException("El equipo está prestado: no se puede cambiar de laboratorio");
        }
        e.setNumeroInventario(inventario);
        aplicar(e, datos);
        return EquipoResponse.de(e);
    }

    /**
     * Cambio rápido de estado. El encargado solo puede hacerlo en los equipos de
     * sus laboratorios y solo entre DISPONIBLE y MANTENIMIENTO; dar de baja (o
     * recuperar algo dado de baja) le toca al SuperAdmin.
     */
    public EquipoResponse cambiarEstado(Long id, EstadoEquipo nuevo, Long usuarioId, Rol rol) {
        Equipo e = buscar(id);
        if (rol != Rol.SUPERADMIN) {
            boolean atiende = e.getLaboratorio().getEncargados().stream()
                    .anyMatch(u -> u.getId().equals(usuarioId));
            if (!atiende) {
                throw new AccessDeniedException("El equipo no es de un laboratorio que atiendas");
            }
            if (nuevo == EstadoEquipo.BAJA || e.getEstado() == EstadoEquipo.BAJA) {
                throw new AccessDeniedException("Solo el administrador puede dar de baja un equipo o recuperarlo");
            }
        }
        if (nuevo != e.getEstado()) {
            cambiarEstado(e, nuevo);
        }
        return EquipoResponse.de(e);
    }

    /** Cambio manual de estado (mantenimiento, baja, volver a disponible). */
    public void cambiarEstado(Equipo e, EstadoEquipo nuevo) {
        if (nuevo == EstadoEquipo.PRESTADO) {
            throw new SolicitudInvalidaException("El estado PRESTADO solo se asigna al entregar un préstamo");
        }
        if (e.getEstado() == EstadoEquipo.PRESTADO) {
            throw new ConflictoException("El equipo está prestado. Registra su devolución antes de cambiar su estado");
        }
        e.setEstado(nuevo);
    }

    public void eliminar(Long id) {
        Equipo e = buscar(id);
        if (prestamos.existsByEquipos_Equipo_Id(id)) {
            throw new ConflictoException(
                    "El equipo aparece en préstamos registrados. Cámbialo a BAJA en lugar de eliminarlo");
        }
        equipos.delete(e);
        fotos.eliminar(e.getFoto());
    }

    /** Pone o reemplaza la foto del equipo. */
    public EquipoResponse ponerFoto(Long id, MultipartFile archivo) {
        Equipo e = buscar(id);
        String anterior = e.getFoto();
        e.setFoto(fotos.guardar(archivo));
        fotos.eliminar(anterior);
        return EquipoResponse.de(e);
    }

    public EquipoResponse quitarFoto(Long id) {
        Equipo e = buscar(id);
        fotos.eliminar(e.getFoto());
        e.setFoto(null);
        return EquipoResponse.de(e);
    }

    @Transactional(readOnly = true)
    public FotoArchivo foto(Long id) {
        Equipo e = buscar(id);
        if (e.getFoto() == null) {
            throw new NoEncontradoException("El equipo no tiene foto");
        }
        Path ruta = fotos.ruta(e.getFoto());
        if (!Files.exists(ruta)) {
            throw new NoEncontradoException("No se encontró el archivo de la foto");
        }
        return new FotoArchivo(ruta, AlmacenFotos.tipo(e.getFoto()));
    }

    public record FotoArchivo(Path ruta, MediaType tipo) {
    }

    Equipo buscar(Long id) {
        return equipos.findById(id)
                .orElseThrow(() -> new NoEncontradoException("El equipo no existe"));
    }

    private void aplicar(Equipo e, EquipoRequest datos) {
        e.setNombre(Textos.limpio(datos.nombre()));
        e.setDescripcion(Textos.limpioONull(datos.descripcion()));
        e.setCategoria(categoriaActiva(datos.categoriaId(), e));
        e.setLaboratorio(laboratorioActivo(datos.laboratorioId(), e));
    }

    /** Debe existir y estar activa (salvo que el equipo ya la tuviera). */
    private Categoria categoriaActiva(Long id, Equipo e) {
        Categoria c = categorias.findById(id)
                .orElseThrow(() -> new SolicitudInvalidaException("La categoría elegida no existe"));
        boolean yaLaTenia = e.getCategoria() != null && e.getCategoria().getId().equals(id);
        if (!c.isActivo() && !yaLaTenia) {
            throw new SolicitudInvalidaException("La categoría " + c.getNombre() + " está desactivada");
        }
        return c;
    }

    private Laboratorio laboratorioActivo(Long id, Equipo e) {
        Laboratorio l = laboratorios.findById(id)
                .orElseThrow(() -> new SolicitudInvalidaException("El laboratorio elegido no existe"));
        boolean yaLoTenia = e.getLaboratorio() != null && e.getLaboratorio().getId().equals(id);
        if (!l.isActivo() && !yaLoTenia) {
            throw new SolicitudInvalidaException("El laboratorio " + l.getNombre() + " está desactivado");
        }
        return l;
    }
}
