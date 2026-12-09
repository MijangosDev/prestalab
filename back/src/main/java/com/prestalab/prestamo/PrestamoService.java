package com.prestalab.prestamo;

import java.time.Clock;
import java.time.Instant;
import java.util.Collection;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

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
import com.prestalab.laboratorio.LaboratorioRepository;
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
    private final LaboratorioRepository laboratorios;
    private final SancionRepository sanciones;
    private final Clock reloj;

    public PrestamoService(PrestamoRepository prestamos, EquipoRepository equipos, UsuarioRepository usuarios,
            LaboratorioRepository laboratorios, SancionRepository sanciones, Clock reloj) {
        this.prestamos = prestamos;
        this.equipos = equipos;
        this.usuarios = usuarios;
        this.laboratorios = laboratorios;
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
        return prestamos.findBySolicitanteIdOrderByFechaSolicitudDescIdDesc(solicitanteId).stream()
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

    // ---------------------------------------------------------------- Encargado

    /**
     * Préstamos por atender. El encargado ve los de sus laboratorios; el SuperAdmin, todos.
     * Sin estados, se muestran los abiertos (solicitados, aprobados, entregados y vencidos).
     */
    @Transactional(readOnly = true)
    public List<PrestamoResponse> bandeja(Long usuarioId, Rol rol, Collection<EstadoPrestamo> estados) {
        Collection<EstadoPrestamo> filtro = estados == null || estados.isEmpty() ? ReglasPrestamo.ABIERTOS : estados;
        List<Prestamo> lista;
        if (rol == Rol.SUPERADMIN) {
            lista = prestamos.findByEstadoInOrderByFechaDevolucionLimiteAsc(filtro);
        } else {
            List<Long> labs = laboratorios.findByEncargados_IdOrderByNombreAsc(usuarioId).stream()
                    .map(Laboratorio::getId).toList();
            lista = labs.isEmpty() ? List.of()
                    : prestamos.findByLaboratorioIdInAndEstadoInOrderByFechaDevolucionLimiteAsc(labs, filtro);
        }
        return lista.stream().map(this::respuesta).toList();
    }

    public PrestamoResponse aprobar(Long id, Long usuarioId, Rol rol) {
        Prestamo p = buscarParaAtender(id, usuarioId, rol);
        exigirEstado(p, EnumSet.of(EstadoPrestamo.SOLICITADO), "aprobar");
        Instant ahora = reloj.instant();
        exigirFechaVigente(p, ahora);
        if (sanciones.existsByUsuarioIdAndActivaTrueAndFechaFinAfter(p.getSolicitante().getId(), ahora)) {
            throw new ConflictoException("El solicitante tiene una sanción vigente");
        }
        exigirEquiposDisponibles(p);
        List<Long> ids = p.getEquipos().stream().map(pe -> pe.getEquipo().getId()).toList();
        if (prestamos.algunoApartado(ids, p.getId())) {
            throw new ConflictoException("Alguno de los equipos ya está apartado en otro préstamo aprobado");
        }
        p.setEstado(EstadoPrestamo.APROBADO);
        p.setAtendidoPor(usuarios.getReferenceById(usuarioId));
        return respuesta(p);
    }

    public PrestamoResponse rechazar(Long id, RechazoRequest datos, Long usuarioId, Rol rol) {
        Prestamo p = buscarParaAtender(id, usuarioId, rol);
        exigirEstado(p, EnumSet.of(EstadoPrestamo.SOLICITADO, EstadoPrestamo.APROBADO), "rechazar");
        p.setEstado(EstadoPrestamo.RECHAZADO);
        p.setObservaciones(Textos.limpio(datos.motivo()));
        p.setAtendidoPor(usuarios.getReferenceById(usuarioId));
        return respuesta(p);
    }

    /** El solicitante recoge el equipo: los equipos pasan a PRESTADO. */
    public PrestamoResponse entregar(Long id, Long usuarioId, Rol rol) {
        Prestamo p = buscarParaAtender(id, usuarioId, rol);
        exigirEstado(p, EnumSet.of(EstadoPrestamo.APROBADO), "entregar");
        Instant ahora = reloj.instant();
        exigirFechaVigente(p, ahora);
        exigirEquiposDisponibles(p);
        p.getEquipos().forEach(pe -> pe.getEquipo().setEstado(EstadoEquipo.PRESTADO));
        p.setEstado(EstadoPrestamo.ENTREGADO);
        p.setFechaEntrega(ahora);
        if (p.getAtendidoPor() == null) {
            p.setAtendidoPor(usuarios.getReferenceById(usuarioId));
        }
        return respuesta(p);
    }

    /**
     * Registra la devolución con el estado de cada equipo:
     * BUENO vuelve a DISPONIBLE, DANADO pasa a MANTENIMIENTO y PERDIDO a BAJA.
     */
    public PrestamoResponse devolver(Long id, DevolucionRequest datos, Long usuarioId, Rol rol) {
        Prestamo p = buscarParaAtender(id, usuarioId, rol);
        exigirEstado(p, EnumSet.of(EstadoPrestamo.ENTREGADO, EstadoPrestamo.VENCIDO), "registrar la devolución de");

        Map<Long, EstadoDevolucion> estados = datos.equipos().stream()
                .collect(Collectors.toMap(DevolucionRequest.EquipoDevuelto::equipoId,
                        DevolucionRequest.EquipoDevuelto::estado, (a, b) -> b));
        Map<Long, PrestamoEquipo> delPrestamo = p.getEquipos().stream()
                .collect(Collectors.toMap(pe -> pe.getEquipo().getId(), Function.identity()));
        if (!estados.keySet().equals(delPrestamo.keySet()) || estados.size() != datos.equipos().size()) {
            throw new SolicitudInvalidaException("Indica el estado de cada equipo del préstamo, una sola vez");
        }

        delPrestamo.forEach((equipoId, pe) -> {
            EstadoDevolucion estado = estados.get(equipoId);
            pe.setEstadoDevolucion(estado);
            pe.getEquipo().setEstado(switch (estado) {
                case BUENO -> EstadoEquipo.DISPONIBLE;
                case DANADO -> EstadoEquipo.MANTENIMIENTO;
                case PERDIDO -> EstadoEquipo.BAJA;
            });
        });
        p.setEstado(EstadoPrestamo.DEVUELTO);
        p.setFechaDevolucion(reloj.instant());
        String observaciones = Textos.limpioONull(datos.observaciones());
        if (observaciones != null) {
            p.setObservaciones(observaciones);
        }
        return respuesta(p);
    }

    // ---------------------------------------------------------------- Consulta

    /** Historial completo para el SuperAdmin, con filtros opcionales. */
    @Transactional(readOnly = true)
    public List<PrestamoResponse> historial(EstadoPrestamo estado, Long laboratorioId) {
        return prestamos.buscar(estado, laboratorioId).stream().map(this::respuesta).toList();
    }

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

    /** El encargado solo atiende préstamos de sus laboratorios; el SuperAdmin, cualquiera. */
    private Prestamo buscarParaAtender(Long id, Long usuarioId, Rol rol) {
        Prestamo p = buscar(id);
        if (rol != Rol.SUPERADMIN && !esEncargadoDe(p.getLaboratorio(), usuarioId)) {
            throw new AccessDeniedException("El préstamo es de un laboratorio que no atiendes");
        }
        return p;
    }

    private static void exigirFechaVigente(Prestamo p, Instant ahora) {
        if (!p.getFechaDevolucionLimite().isAfter(ahora)) {
            throw new ConflictoException("La fecha de devolución ya pasó. Rechaza la solicitud");
        }
    }

    private static void exigirEquiposDisponibles(Prestamo p) {
        for (PrestamoEquipo pe : p.getEquipos()) {
            if (pe.getEquipo().getEstado() != EstadoEquipo.DISPONIBLE) {
                throw new ConflictoException("El equipo " + pe.getEquipo().getNombre() + " ya no está disponible");
            }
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
