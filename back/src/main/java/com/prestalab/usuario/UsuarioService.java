package com.prestalab.usuario;

import java.util.List;
import java.util.Locale;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.prestalab.comun.ConflictoException;
import com.prestalab.comun.NoEncontradoException;
import com.prestalab.comun.Textos;
import com.prestalab.laboratorio.LaboratorioRepository;
import com.prestalab.prestamo.PrestamoRepository;
import com.prestalab.sancion.SancionRepository;

@Service
@Transactional
public class UsuarioService {

    private final UsuarioRepository usuarios;
    private final LaboratorioRepository laboratorios;
    private final PrestamoRepository prestamos;
    private final SancionRepository sanciones;
    private final PasswordEncoder passwordEncoder;

    public UsuarioService(UsuarioRepository usuarios, LaboratorioRepository laboratorios,
            PrestamoRepository prestamos, SancionRepository sanciones, PasswordEncoder passwordEncoder) {
        this.usuarios = usuarios;
        this.laboratorios = laboratorios;
        this.prestamos = prestamos;
        this.sanciones = sanciones;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public List<UsuarioDetalle> buscar(Rol rol, Boolean activo, String texto) {
        String t = Textos.limpioONull(texto);
        String patron = t == null ? null : "%" + t.toLowerCase(Locale.ROOT) + "%";
        return usuarios.buscar(rol, activo, patron).stream().map(UsuarioDetalle::de).toList();
    }

    @Transactional(readOnly = true)
    public UsuarioDetalle obtener(Long id) {
        return UsuarioDetalle.de(buscar(id));
    }

    public UsuarioDetalle crear(UsuarioCrearRequest datos) {
        String correo = normalizarCorreo(datos.correo());
        String matricula = Textos.limpioONull(datos.matricula());
        if (usuarios.existsByCorreoIgnoreCase(correo)) {
            throw new ConflictoException("Ya hay un usuario con el correo " + correo);
        }
        if (matricula != null && usuarios.existsByMatricula(matricula)) {
            throw new ConflictoException("Ya hay un usuario con la matrícula " + matricula);
        }
        Usuario u = new Usuario();
        u.setNombre(Textos.limpio(datos.nombre()));
        u.setCorreo(correo);
        u.setMatricula(matricula);
        u.setRol(datos.rol());
        u.setPassword(passwordEncoder.encode(datos.password()));
        return UsuarioDetalle.de(usuarios.save(u));
    }

    public UsuarioDetalle actualizar(Long id, UsuarioActualizarRequest datos, Long actorId) {
        Usuario u = buscar(id);
        String correo = normalizarCorreo(datos.correo());
        String matricula = Textos.limpioONull(datos.matricula());
        if (usuarios.existsByCorreoIgnoreCaseAndIdNot(correo, id)) {
            throw new ConflictoException("Ya hay un usuario con el correo " + correo);
        }
        if (matricula != null && usuarios.existsByMatriculaAndIdNot(matricula, id)) {
            throw new ConflictoException("Ya hay un usuario con la matrícula " + matricula);
        }

        boolean pierdeAdmin = u.getRol() == Rol.SUPERADMIN
                && (datos.rol() != Rol.SUPERADMIN || !datos.activo());
        if (pierdeAdmin && id.equals(actorId)) {
            throw new ConflictoException("No puedes quitarte el rol de SuperAdmin ni desactivar tu propia cuenta");
        }
        if (pierdeAdmin && u.isActivo() && usuarios.countByRolAndActivoTrue(Rol.SUPERADMIN) <= 1) {
            throw new ConflictoException("Debe quedar al menos un SuperAdmin activo");
        }
        // Si deja de ser encargado, se quita de los laboratorios que atendía
        if (u.getRol() == Rol.ENCARGADO && datos.rol() != Rol.ENCARGADO) {
            quitarDeLaboratorios(u);
        }

        u.setNombre(Textos.limpio(datos.nombre()));
        u.setCorreo(correo);
        u.setMatricula(matricula);
        u.setRol(datos.rol());
        u.setActivo(datos.activo());
        return UsuarioDetalle.de(u);
    }

    public void cambiarPassword(Long id, PasswordRequest datos) {
        Usuario u = buscar(id);
        u.setPassword(passwordEncoder.encode(datos.password()));
    }

    public void eliminar(Long id, Long actorId) {
        if (id.equals(actorId)) {
            throw new ConflictoException("No puedes eliminar tu propia cuenta");
        }
        Usuario u = buscar(id);
        if (prestamos.existsBySolicitanteIdOrAtendidoPorId(id, id)
                || sanciones.existsByUsuarioIdOrRegistradaPorId(id, id)) {
            throw new ConflictoException(
                    "El usuario tiene préstamos o sanciones en su historial. Desactívalo en lugar de eliminarlo");
        }
        quitarDeLaboratorios(u);
        usuarios.delete(u);
    }

    private void quitarDeLaboratorios(Usuario u) {
        laboratorios.findByEncargados_IdOrderByNombreAsc(u.getId())
                .forEach(l -> l.getEncargados().remove(u));
    }

    private Usuario buscar(Long id) {
        return usuarios.findById(id)
                .orElseThrow(() -> new NoEncontradoException("El usuario no existe"));
    }

    private static String normalizarCorreo(String correo) {
        return correo.trim().toLowerCase(Locale.ROOT);
    }
}
