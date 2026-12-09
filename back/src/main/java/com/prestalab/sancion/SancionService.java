package com.prestalab.sancion;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.EnumSet;
import java.util.List;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.prestalab.comun.ConflictoException;
import com.prestalab.comun.NoEncontradoException;
import com.prestalab.comun.Textos;
import com.prestalab.laboratorio.Laboratorio;
import com.prestalab.laboratorio.LaboratorioRepository;
import com.prestalab.prestamo.EstadoPrestamo;
import com.prestalab.prestamo.Prestamo;
import com.prestalab.prestamo.PrestamoRepository;
import com.prestalab.usuario.Rol;
import com.prestalab.usuario.UsuarioRepository;

@Service
@Transactional
public class SancionService {

    /** Solo se sanciona por préstamos ya entregados. */
    private static final EnumSet<EstadoPrestamo> SANCIONABLES =
            EnumSet.of(EstadoPrestamo.ENTREGADO, EstadoPrestamo.VENCIDO, EstadoPrestamo.DEVUELTO);

    private final SancionRepository sanciones;
    private final PrestamoRepository prestamos;
    private final LaboratorioRepository laboratorios;
    private final UsuarioRepository usuarios;
    private final Clock reloj;

    public SancionService(SancionRepository sanciones, PrestamoRepository prestamos,
            LaboratorioRepository laboratorios, UsuarioRepository usuarios, Clock reloj) {
        this.sanciones = sanciones;
        this.prestamos = prestamos;
        this.laboratorios = laboratorios;
        this.usuarios = usuarios;
        this.reloj = reloj;
    }

    public SancionResponse registrar(SancionRequest datos, Long actorId, Rol rol) {
        Prestamo p = prestamos.findById(datos.prestamoId())
                .orElseThrow(() -> new NoEncontradoException("El préstamo no existe"));
        exigirQueAtiende(p.getLaboratorio(), actorId, rol);
        if (!SANCIONABLES.contains(p.getEstado())) {
            throw new ConflictoException("Solo se sanciona por préstamos entregados, vencidos o devueltos");
        }
        if (sanciones.existsByPrestamoIdAndActivaTrue(p.getId())) {
            throw new ConflictoException("Este préstamo ya tiene una sanción activa");
        }
        Sancion s = new Sancion();
        s.setUsuario(p.getSolicitante());
        s.setPrestamo(p);
        s.setTipo(datos.tipo());
        s.setMotivo(Textos.limpio(datos.motivo()));
        s.setFechaFin(reloj.instant().plus(Duration.ofDays(datos.dias())));
        s.setRegistradaPor(usuarios.getReferenceById(actorId));
        return respuesta(sanciones.save(s));
    }

    /** Termina la sanción antes de tiempo. */
    public SancionResponse levantar(Long id, Long actorId, Rol rol) {
        Sancion s = sanciones.findById(id)
                .orElseThrow(() -> new NoEncontradoException("La sanción no existe"));
        if (rol != Rol.SUPERADMIN) {
            if (s.getPrestamo() == null) {
                throw new AccessDeniedException("Solo el SuperAdmin puede levantar esta sanción");
            }
            exigirQueAtiende(s.getPrestamo().getLaboratorio(), actorId, rol);
        }
        if (!s.isActiva()) {
            throw new ConflictoException("La sanción ya estaba levantada");
        }
        s.setActiva(false);
        return respuesta(s);
    }

    @Transactional(readOnly = true)
    public List<SancionResponse> mias(Long usuarioId) {
        return sanciones.findByUsuarioIdOrderByFechaInicioDesc(usuarioId).stream()
                .map(this::respuesta).toList();
    }

    /** El SuperAdmin ve todas; el encargado, las de préstamos de sus laboratorios. */
    @Transactional(readOnly = true)
    public List<SancionResponse> listar(Long actorId, Rol rol, boolean soloVigentes) {
        List<Sancion> lista;
        if (rol == Rol.SUPERADMIN) {
            lista = sanciones.findAllByOrderByFechaInicioDesc();
        } else {
            List<Long> labs = laboratorios.findByEncargados_IdOrderByNombreAsc(actorId).stream()
                    .map(Laboratorio::getId).toList();
            lista = labs.isEmpty() ? List.of() : sanciones.findByPrestamoLaboratorioIdInOrderByFechaInicioDesc(labs);
        }
        Instant ahora = reloj.instant();
        return lista.stream()
                .map(s -> SancionResponse.de(s, ahora))
                .filter(r -> !soloVigentes || r.vigente())
                .toList();
    }

    private static void exigirQueAtiende(Laboratorio lab, Long actorId, Rol rol) {
        boolean encargado = lab.getEncargados().stream().anyMatch(u -> u.getId().equals(actorId));
        if (rol != Rol.SUPERADMIN && !encargado) {
            throw new AccessDeniedException("El préstamo es de un laboratorio que no atiendes");
        }
    }

    private SancionResponse respuesta(Sancion s) {
        return SancionResponse.de(s, reloj.instant());
    }
}
