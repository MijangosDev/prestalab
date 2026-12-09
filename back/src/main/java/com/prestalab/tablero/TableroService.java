package com.prestalab.tablero;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.prestalab.equipo.EstadoEquipo;
import com.prestalab.laboratorio.Laboratorio;
import com.prestalab.laboratorio.LaboratorioRepository;
import com.prestalab.prestamo.EstadoPrestamo;
import com.prestalab.sancion.SancionRepository;
import com.prestalab.usuario.Rol;

@Service
@Transactional(readOnly = true)
public class TableroService {

    static final int TOP_PEDIDOS = 5;
    static final Duration VENTANA_POR_VENCER = Duration.ofHours(24);
    /** Id que no existe, para que "in :labs" funcione con una lista sin laboratorios. */
    private static final List<Long> NINGUNO = List.of(-1L);

    private final TableroRepository tablero;
    private final SancionRepository sanciones;
    private final LaboratorioRepository laboratorios;
    private final Clock reloj;

    public TableroService(TableroRepository tablero, SancionRepository sanciones,
            LaboratorioRepository laboratorios, Clock reloj) {
        this.tablero = tablero;
        this.sanciones = sanciones;
        this.laboratorios = laboratorios;
        this.reloj = reloj;
    }

    /** El SuperAdmin ve todo el sistema; el encargado, solo sus laboratorios. */
    public TableroResponse resumen(Long usuarioId, Rol rol) {
        boolean todos = rol == Rol.SUPERADMIN;
        List<Long> labs = todos ? NINGUNO : laboratoriosDe(usuarioId);
        Instant ahora = reloj.instant();

        Map<EstadoPrestamo, Long> prestamos = conteo(EstadoPrestamo.class, tablero.prestamosPorEstado(todos, labs));
        Map<EstadoEquipo, Long> equipos = conteo(EstadoEquipo.class, tablero.equiposPorEstado(todos, labs));

        List<TableroResponse.EquipoPedido> masPedidos = tablero
                .masPedidos(todos, labs, PageRequest.of(0, TOP_PEDIDOS)).stream()
                .map(f -> new TableroResponse.EquipoPedido((Long) f[0], (String) f[1], (String) f[2], (Long) f[3]))
                .toList();

        List<TableroResponse.PorVencer> porVencer = tablero
                .porVencer(ahora, ahora.plus(VENTANA_POR_VENCER), todos, labs).stream()
                .map(p -> new TableroResponse.PorVencer(p.getId(), p.getSolicitante().getNombre(),
                        p.getLaboratorio().getNombre(), p.getFechaDevolucionLimite()))
                .toList();

        return new TableroResponse(prestamos, equipos, sanciones.contarVigentes(ahora, todos, labs),
                masPedidos, porVencer);
    }

    private List<Long> laboratoriosDe(Long usuarioId) {
        List<Long> ids = laboratorios.findByEncargados_IdOrderByNombreAsc(usuarioId).stream()
                .map(Laboratorio::getId).toList();
        return ids.isEmpty() ? NINGUNO : ids;
    }

    /** Convierte filas [estado, cantidad] en un mapa con todos los estados (0 si no aparece). */
    private static <E extends Enum<E>> Map<E, Long> conteo(Class<E> tipo, List<Object[]> filas) {
        Map<E, Long> mapa = new EnumMap<>(tipo);
        for (E estado : tipo.getEnumConstants()) {
            mapa.put(estado, 0L);
        }
        for (Object[] fila : filas) {
            mapa.put(tipo.cast(fila[0]), (Long) fila[1]);
        }
        return mapa;
    }
}
