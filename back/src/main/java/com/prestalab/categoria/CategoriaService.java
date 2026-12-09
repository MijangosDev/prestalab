package com.prestalab.categoria;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.prestalab.comun.ConflictoException;
import com.prestalab.comun.NoEncontradoException;
import com.prestalab.comun.Textos;
import com.prestalab.equipo.EquipoRepository;

@Service
@Transactional
public class CategoriaService {

    private final CategoriaRepository categorias;
    private final EquipoRepository equipos;

    public CategoriaService(CategoriaRepository categorias, EquipoRepository equipos) {
        this.categorias = categorias;
        this.equipos = equipos;
    }

    @Transactional(readOnly = true)
    public List<CategoriaResponse> listar(boolean incluirInactivas) {
        List<Categoria> lista = incluirInactivas
                ? categorias.findAllByOrderByNombreAsc()
                : categorias.findByActivoTrueOrderByNombreAsc();
        return lista.stream().map(CategoriaResponse::de).toList();
    }

    @Transactional(readOnly = true)
    public CategoriaResponse obtener(Long id) {
        return CategoriaResponse.de(buscar(id));
    }

    public CategoriaResponse crear(CategoriaRequest datos) {
        String nombre = Textos.limpio(datos.nombre());
        if (categorias.existsByNombreIgnoreCase(nombre)) {
            throw new ConflictoException("Ya existe una categoría llamada '" + nombre + "'");
        }
        Categoria c = new Categoria();
        aplicar(c, datos, nombre);
        return CategoriaResponse.de(categorias.save(c));
    }

    public CategoriaResponse actualizar(Long id, CategoriaRequest datos) {
        Categoria c = buscar(id);
        String nombre = Textos.limpio(datos.nombre());
        if (categorias.existsByNombreIgnoreCaseAndIdNot(nombre, id)) {
            throw new ConflictoException("Ya existe una categoría llamada '" + nombre + "'");
        }
        aplicar(c, datos, nombre);
        return CategoriaResponse.de(c);
    }

    public void eliminar(Long id) {
        Categoria c = buscar(id);
        if (equipos.existsByCategoriaId(id)) {
            throw new ConflictoException(
                    "La categoría tiene equipos registrados. Desactívala en lugar de eliminarla");
        }
        categorias.delete(c);
    }

    Categoria buscar(Long id) {
        return categorias.findById(id)
                .orElseThrow(() -> new NoEncontradoException("La categoría no existe"));
    }

    private static void aplicar(Categoria c, CategoriaRequest datos, String nombre) {
        c.setNombre(nombre);
        c.setDescripcion(Textos.limpioONull(datos.descripcion()));
        if (datos.activo() != null) {
            c.setActivo(datos.activo());
        }
    }
}
