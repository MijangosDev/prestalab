package com.prestalab.prestamo;

import java.time.Clock;
import java.time.Instant;
import java.util.EnumSet;
import java.util.List;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.prestalab.comun.ConflictoException;
import com.prestalab.comun.NoEncontradoException;
import com.prestalab.comun.SolicitudInvalidaException;
import com.prestalab.comun.Textos;
import com.prestalab.equipo.Equipo;
import com.prestalab.equipo.EquipoRepository;
import com.prestalab.equipo.EstadoEquipo;
import com.prestalab.laboratorio.Laboratorio;
import com.prestalab.sancion.SancionRepository;
import com.prestalab.usuario.Rol;
import com.prestalab.usuario.Usuario;
import com.prestalab.usuario.UsuarioRepository;

@Service
@Transactional
public class PrestamoService {

    private final PrestamoRepository prestamos;
    private final EquipoRepository equipos;
    private final UsuarioRepository usuarios;
    private final SancionRepository sanciones;
    private final Clock reloj;

    public PrestamoService(PrestamoRepository prestamos, EquipoRepository equipos, UsuarioRepository usuarios,
            SancionRepository sanciones, Clock reloj) {
        this.prestamos = prestamos;
        this.equipos = equipos;
        this.usuarios = usuarios;
        this.sanciones = sanciones;
        this.reloj = reloj;
    }

    // ---------------------------------------------------------------- Solicitante

    public PrestamoResponse solicitar(Long solicitanteId, PrestamoRequest datos) {
        Instant ahora = reloj.instant();
        Usuario solicitante = usuarios.findById(solicitanteId)
                .orElseThrow(() -> new NoEncontradoException("El usuario no existe"));

        verificarQuePuedePedir(solicitanteId, ahora);
        verificarFecha(datos.fechaDevolucionLimite(), ahora);

        List<Equipo> elegidos = equipos.findAllById(datos.equipoIds());
        if (elegidos.size() != datos.equipoIds().size()) {
            throw new SolicitudInvalidaException("Alguno de los equipos no existe");
        }
        Laboratorio laboratorio = elegidos.get(0).getLaboratorio();
        for (Equipo e : elegidos) {
            if (!e.getLaboratorio().getId().equals(laboratorio.getId())) {
                throw new SolicitudInvalidaException("Todos los equipos deben ser del mismo laboratorio");
            }
            if (e.getEstado() != EstadoEquipo.DISPONIBLE || !e.getCategoria().isActivo()) {
                throw new ConflictoException("El equipo " + e.getNombre() + " no está disponible");
            }
        }
        if (!laboratorio.isActivo()) {
            throw new ConflictoException("El laboratorio " + laboratorio.getNombre() + " no está recibiendo solicitudes");
        }
        if (prestamos.algunoApartado(datos.equipoIds(), -1L)) {
            throw new ConflictoException("Alguno de los equipos ya está apartado para otro préstamo");
        }

        Prestamo p = new Prestamo();
        p.setSolicitante(solicitante);
        p.setLaboratorio(laboratorio);
        p.setFechaDevolucionLimite(datos.fechaDevolucionLimite());
        p.setMotivo(Textos.limpioONull(datos.motivo()));
        elegidos.forEach(p::agregarEquipo);
        return respuesta(prestamos.save(p));
    }

    @Transactional(readOnly = true)
    public List<PrestamoResponse> mios(Long solicitanteId) {
        return prestamos.findBySolicitanteIdOrderByFechaSolicitudDesc(solicitanteId).stream()
                .map(this::respuesta).toList();
    }

    /** El solicitante cancela su préstamo mientras no se le haya entregado. */
    public PrestamoResponse cancelar(Long id, Long solicitanteId) {
        Prestamo p = buscar(id);
        if (!p.getSolicitante().getId().equals(solicitanteId)) {
            throw new AccessDeniedException("No es tu préstamo");
        }
        exigirEstado(p, EnumSet.of(EstadoPrestamo.SOLICITADO, EstadoPrestamo.APROBADO), "cancelar");
        p.setEstado(EstadoPrestamo.CANCELADO);
        return respuesta(p);
    }

    // ---------------------------------------------------------------- Consulta

    /** Lo ve su solicitante, un encargado de su laboratorio o el SuperAdmin. */
    @Transactional(readOnly = true)
    public PrestamoResponse obtener(Long id, Long usuarioId, Rol rol) {
        Prestamo p = buscar(id);
        boolean esDueno = p.getSolicitante().getId().equals(usuarioId);
        if (!esDueno && rol != Rol.SUPERADMIN && !esEncargadoDe(p.getLaboratorio(), usuarioId)) {
            throw new AccessDeniedException("No puedes ver este préstamo");
        }
        return respuesta(p);
    }

    // ---------------------------------------------------------------- Apoyo

    private void verificarQuePuedePedir(Long solicitanteId, Instant ahora) {
        if (sanciones.existsByUsuarioIdAndActivaTrueAndFechaFinAfter(solicitanteId, ahora)) {
            throw new ConflictoException("Tienes una sanción vigente. No puedes pedir préstamos hasta que termine");
        }
        if (prestamos.existsBySolicitanteIdAndEstado(solicitanteId, EstadoPrestamo.VENCIDO)) {
            throw new ConflictoException("Tienes un préstamo vencido. Devuélvelo antes de pedir otro");
        }
        if (prestamos.countBySolicitanteIdAndEstadoIn(solicitanteId, ReglasPrestamo.ABIERTOS)
                >= ReglasPrestamo.MAX_ACTIVOS) {
            throw new ConflictoException("Ya tienes " + ReglasPrestamo.MAX_ACTIVOS
                    + " préstamos abiertos. Termina alguno antes de pedir otro");
        }
    }

    private static void verificarFecha(Instant limite, Instant ahora) {
        if (limite.isBefore(ahora.plus(ReglasPrestamo.ANTICIPACION_MINIMA))) {
            throw new SolicitudInvalidaException("La devolución debe ser al menos 30 minutos después de ahora");
        }
        if (limite.isAfter(ahora.plus(ReglasPrestamo.PLAZO_MAXIMO))) {
            throw new SolicitudInvalidaException("El préstamo no puede durar más de 14 días");
        }
    }

    static void exigirEstado(Prestamo p, EnumSet<EstadoPrestamo> permitidos, String accion) {
        if (!permitidos.contains(p.getEstado())) {
            throw new ConflictoException("No se puede " + accion + " un préstamo en estado "
                    + p.getEstado().name().toLowerCase());
        }
    }

    static boolean esEncargadoDe(Laboratorio laboratorio, Long usuarioId) {
        return laboratorio.getEncargados().stream().anyMatch(u -> u.getId().equals(usuarioId));
    }

    Prestamo buscar(Long id) {
        return prestamos.findById(id)
                .orElseThrow(() -> new NoEncontradoException("El préstamo no existe"));
    }

    private PrestamoResponse respuesta(Prestamo p) {
        return PrestamoResponse.de(p, reloj.instant());
    }
}
