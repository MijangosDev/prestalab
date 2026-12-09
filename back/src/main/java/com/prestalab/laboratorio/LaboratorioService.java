package com.prestalab.laboratorio;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.prestalab.comun.ConflictoException;
import com.prestalab.comun.NoEncontradoException;
import com.prestalab.comun.SolicitudInvalidaException;
import com.prestalab.comun.Textos;
import com.prestalab.equipo.EquipoRepository;
import com.prestalab.prestamo.PrestamoRepository;
import com.prestalab.usuario.Rol;
import com.prestalab.usuario.Usuario;
import com.prestalab.usuario.UsuarioRepository;

@Service
@Transactional
public class LaboratorioService {

    private final LaboratorioRepository laboratorios;
    private final UsuarioRepository usuarios;
    private final EquipoRepository equipos;
    private final PrestamoRepository prestamos;

    public LaboratorioService(LaboratorioRepository laboratorios, UsuarioRepository usuarios,
            EquipoRepository equipos, PrestamoRepository prestamos) {
        this.laboratorios = laboratorios;
        this.usuarios = usuarios;
        this.equipos = equipos;
        this.prestamos = prestamos;
    }

    @Transactional(readOnly = true)
    public List<LaboratorioResponse> listar(boolean incluirInactivos) {
        List<Laboratorio> lista = incluirInactivos
                ? laboratorios.findAllByOrderByNombreAsc()
                : laboratorios.findByActivoTrueOrderByNombreAsc();
        return lista.stream().map(LaboratorioResponse::de).toList();
    }

    /** Laboratorios que atiende el encargado. */
    @Transactional(readOnly = true)
    public List<LaboratorioResponse> deEncargado(Long usuarioId) {
        return laboratorios.findByEncargados_IdOrderByNombreAsc(usuarioId).stream()
                .map(LaboratorioResponse::de).toList();
    }

    @Transactional(readOnly = true)
    public LaboratorioResponse obtener(Long id) {
        return LaboratorioResponse.de(buscar(id));
    }

    public LaboratorioResponse crear(LaboratorioRequest datos) {
        String nombre = Textos.limpio(datos.nombre());
        if (laboratorios.existsByNombreIgnoreCase(nombre)) {
            throw new ConflictoException("Ya existe un laboratorio llamado '" + nombre + "'");
        }
        Laboratorio l = new Laboratorio();
        aplicar(l, datos, nombre);
        return LaboratorioResponse.de(laboratorios.save(l));
    }

    public LaboratorioResponse actualizar(Long id, LaboratorioRequest datos) {
        Laboratorio l = buscar(id);
        String nombre = Textos.limpio(datos.nombre());
        if (laboratorios.existsByNombreIgnoreCaseAndIdNot(nombre, id)) {
            throw new ConflictoException("Ya existe un laboratorio llamado '" + nombre + "'");
        }
        aplicar(l, datos, nombre);
        return LaboratorioResponse.de(l);
    }

    public void eliminar(Long id) {
        Laboratorio l = buscar(id);
        if (equipos.existsByLaboratorioId(id) || prestamos.existsByLaboratorioId(id)) {
            throw new ConflictoException(
                    "El laboratorio tiene equipos o préstamos registrados. Desactívalo en lugar de eliminarlo");
        }
        laboratorios.delete(l);
    }

    Laboratorio buscar(Long id) {
        return laboratorios.findById(id)
                .orElseThrow(() -> new NoEncontradoException("El laboratorio no existe"));
    }

    private void aplicar(Laboratorio l, LaboratorioRequest datos, String nombre) {
        l.setNombre(nombre);
        l.setEdificio(Textos.limpio(datos.edificio()));
        l.setUbicacion(Textos.limpioONull(datos.ubicacion()));
        if (datos.activo() != null) {
            l.setActivo(datos.activo());
        }
        l.setEncargados(encargadosValidos(datos.encargadoIds()));
    }

    /** Solo usuarios existentes, activos y con rol ENCARGADO. */
    private Set<Usuario> encargadosValidos(Set<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return new HashSet<>();
        }
        List<Usuario> encontrados = usuarios.findAllById(ids);
        if (encontrados.size() != ids.size()) {
            throw new SolicitudInvalidaException("Alguno de los encargados no existe");
        }
        for (Usuario u : encontrados) {
            if (u.getRol() != Rol.ENCARGADO || !u.isActivo()) {
                throw new SolicitudInvalidaException(
                        u.getNombre() + " no es un encargado activo");
            }
        }
        return new HashSet<>(encontrados);
    }
}
